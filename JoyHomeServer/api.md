# JoyHomeServer 接口文档

- 版本：v1.7（2026-12-23）
- 服务名称：JoyHomeServer
- 默认端口：`8080`（本地调试也可用 `18081`）
- Base URL（本地）：`http://127.0.0.1:8080`
- Base URL（远程，示例）：`http://<服务器IP>:8080`
- 请求/响应数据格式：JSON（`Content-Type: application/json`）
- 字符编码：UTF-8
- 注册、登录、成员列表接口无需登录；`/api/auth/me` 和 `/api/auth/logout` 需要 `Authorization: Bearer <token>`；其余接口暂未做全局鉴权

---

## 一、接口总览

| 序号 | 方法 | 路径 | 说明 | 需要登录 | 请求体 | 返回 |
|---|---|---|---|---|---|---|
| 1 | POST | `/api/auth/register` | 完整注册（姓名、性别、手机号、密码等），只返回成功状态 | 否 | JSON | `null` |
| 2 | POST | `/api/auth/login` | 手机号 + 密码登录，返回 token 字符串 | 否 | JSON | `String`（token） |
| 3 | GET | `/api/auth/me` | 用 JWT 获取当前用户资料 | 是（Bearer token） | 无 | `User` |
| 4 | POST | `/api/auth/logout` | 退出登录，使当前账号所有 token 失效 | 是（Bearer token） | 无 | `null` |
| 5 | GET | `/api/users` | 获取所有家庭成员信息 | 否 | 无 | `User[]` |

---

## 二、通用响应结构

所有接口统一返回：

```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

| 字段 | 类型 | 说明 |
|---|---|---|
| code | int | 业务状态码：200 成功；400 参数/业务错误；404 接口不存在；500 服务器错误 |
| message | string | 提示信息 |
| data | object / array / null | 业务数据，失败时为 `null` |

> **重要**：本项目即使业务失败，HTTP 状态码通常也是 `200`，前端必须以响应体里的 `code` 判断成功与否，不要只看 HTTP 状态码。

### 通用错误示例

```json
{
  "code": 400,
  "message": "手机号格式不正确",
  "data": null
}
```

---

## 三、接口详情

### 1. 注册账号

**接口地址**

```
POST /api/auth/register
```

**功能说明**

提交真实姓名、性别、手机号、登录密码（可选出生时间、家庭关系、备注），一次性创建 `account` 账号和 `user` 家庭成员资料，并把 `account.user_id` 指向新建的成员。注册成功只返回成功状态，不返回 token 和用户资料。

**请求头**

| 名称 | 是否必填 | 值 |
|---|---|---|
| Content-Type | 是 | `application/json` |

**请求参数（Body）**

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| name | string | 是 | 真实姓名，长度 1–50，前后空格会被去除 |
| gender | int | 是 | 性别：1-男，2-女（不接受 0 或其它值） |
| phone | string | 是 | 手机号，必须是 11 位中国大陆手机号，正则：`^1[3-9]\d{9}$`；前后空格会被去除 |
| password | string | 是 | 登录密码，长度 6–32 位（不 trim，空格会计入长度） |
| birthTime | string | 否 | 出生年月日时分，ISO 格式：`yyyy-MM-ddTHH:mm:ss`，如 `1985-03-12T07:45:00` |
| relation | string | 否 | 家庭关系，如父亲/母亲/儿子/女儿，长度 ≤ 20；空串按未填处理 |
| remark | string | 否 | 备注，长度 ≤ 255；空串按未填处理 |

**请求示例**

```json
{
  "name": "张伟",
  "gender": 1,
  "phone": "13800138000",
  "password": "abc123456",
  "birthTime": "1985-03-12T07:45:00",
  "relation": "父亲",
  "remark": "家庭管理员"
}
```

**成功响应**

```json
{
  "code": 200,
  "message": "success",
  "data": null
}
```

**响应字段说明**

| 字段 | 类型 | 说明 |
|---|---|---|
| code | int | 200 表示注册成功 |
| message | string | `success` |
| data | null | 注册接口不返回业务数据 |

> 注册不再返回 token 和用户资料；如需登录态或用户资料，走后续的登录接口。

**失败响应**

| 场景 | code | message |
|---|---|---|
| name 为空或只有空格 | 400 | 真实姓名不能为空 |
| name 超过 50 个字符 | 400 | 真实姓名长度不能超过50 |
| gender 不是 1 或 2 | 400 | 性别只能为1（男）或2（女） |
| phone 为空 / 格式不对 | 400 | 手机号格式不正确 |
| password 为空 / 长度不在 6–32 | 400 | 密码长度需为6-32位 |
| relation 超过 20 个字符 | 400 | 家庭关系长度不能超过20 |
| remark 超过 255 个字符 | 400 | 备注长度不能超过255 |
| 手机号已注册 | 400 | 手机号已注册 |
| 请求体不是合法 JSON / 日期格式错误 | 400 | 请求参数格式错误 |
| 未捕获的服务器异常 | 500 | 服务器内部错误 |

失败示例：

```json
{
  "code": 400,
  "message": "手机号已注册",
  "data": null
}
```

**业务说明**

- 手机号唯一，一个手机号只能注册一次；
- 注册会在**同一个事务**里先创建 `user`（家庭成员资料），再创建 `account`（账号）并回填 `account.user_id`；任一步失败整体回滚，不会留下半条数据；
- 注册成功后，该成员会出现在 `GET /api/users` 列表中；
- 注册**不填写头像**，新建成员的 `avatar` 为空（`null`），用户登录后可通过头像修改接口更新（该接口待实现）；
- 注册成功只返回 `code=200, message=success, data=null`，不返回 token 和用户资料；
- 当前密码为**明文存储**，仅用于开发阶段，生产环境应改为 BCrypt 等加盐哈希。

---

### 2. 登录

**接口地址**

```
POST /api/auth/login
```

**功能说明**

手机号 + 密码登录。校验通过后签发 JWT，接口只返回 token 字符串；用户资料请用该 token 调用 `/api/auth/me` 获取。

**请求头**

| 名称 | 是否必填 | 值 |
|---|---|---|
| Content-Type | 是 | `application/json` |

**请求参数（Body）**

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| phone | string | 是 | 注册手机号，前后空格会被去除 |
| password | string | 是 | 登录密码（不 trim） |

**请求示例**

```json
{
  "phone": "13800138000",
  "password": "abc123456"
}
```

**成功响应**

```json
{
  "code": 200,
  "message": "success",
  "data": "eyJhbGciOiJIUzI1NiJ9..."
}
```

**响应字段说明**

| 字段 | 类型 | 说明 |
|---|---|---|
| code | int | 200 表示登录成功 |
| message | string | `success` |
| data | string | JWT token，后续请求放在 `Authorization: Bearer <token>` |

**失败响应**

| 场景 | code | message |
|---|---|---|
| phone 或 password 为空 | 400 | 手机号或密码错误 |
| 账号不存在或密码错误 | 400 | 手机号或密码错误 |
| 请求体不是合法 JSON | 400 | 请求参数格式错误 |
| 未捕获的服务器异常 | 500 | 服务器内部错误 |

**业务说明**

- 不区分“账号不存在”和“密码错误”，统一返回 `手机号或密码错误`，避免账号枚举；
- token 默认有效期 **30 天**（43200 分钟），可通过 `JWT_EXPIRE_MINUTES` 环境变量调整；
- 当前密码为明文比对，后续应改为 BCrypt；
- 登录成功只返回 token，不返回用户资料；用 token 调用 `/api/auth/me` 获取姓名、头像等信息。

---

### 3. 获取当前登录用户

**接口地址**

```
GET /api/auth/me
```

**功能说明**

根据请求头里的 JWT 解析当前账号，返回关联的家庭成员资料。这是目前唯一会校验 token 的接口。

**请求头**

| 名称 | 是否必填 | 值 |
|---|---|---|
| Authorization | 是 | `Bearer <token>` |

**请求参数**

无（token 放在请求头）。

**成功响应**

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 34,
    "name": "张伟",
    "gender": 1,
    "phone": "13800138000",
    "avatar": null,
    "birthTime": "1985-03-12T07:45:00",
    "relation": "父亲",
    "remark": "家庭管理员",
    "createTime": "2026-12-23T13:21:20",
    "updateTime": "2026-12-23T13:21:20"
  }
}
```

**失败响应**

| 场景 | code | message |
|---|---|---|
| 缺少 Authorization 或不是 `Bearer ` 开头 | 401 | 未登录或 token 缺失 |
| token 格式错误、签名不匹配或已过期 | 401 | token 无效或已过期 |
| token 对应账号不存在 | 401 | 账号不存在 |
| token 版本不匹配（已退出登录） | 401 | token 已失效，请重新登录 |
| 未捕获的服务器异常 | 500 | 服务器内部错误 |

**说明**

- `data` 可能是 `null`（历史账号未关联 `user` 资料）；
- 其他接口（注册、登录、成员列表）目前**尚未强制**校验 token；
- 后续可把 token 校验抽成全局拦截器，保护更多接口。

---

### 4. 退出登录

**接口地址**

```
POST /api/auth/logout
```

**功能说明**

退出当前账号：递增 `account.token_version`，使该账号**所有已签发的 token 立即失效**。之后需要用手机号 + 密码重新登录获取新 token。

**请求头**

| 名称 | 是否必填 | 值 |
|---|---|---|
| Authorization | 是 | `Bearer <token>` |

**请求参数**

无（token 放在请求头）。

**成功响应**

```json
{
  "code": 200,
  "message": "success",
  "data": null
}
```

**失败响应**

| 场景 | code | message |
|---|---|---|
| 缺少 Authorization 或不是 `Bearer ` 开头 | 401 | 未登录或 token 缺失 |
| token 格式错误、签名不匹配或已过期 | 401 | token 无效或已过期 |
| token 对应账号不存在 | 401 | 账号不存在 |

**说明**

- 服务端通过 token 版本号实现退出：退出后旧 token 立即失效；
- 同一账号**所有设备**上的 token 都会失效；如需只让当前设备退出，需要改用 Redis/数据库 token 黑名单方案；
- 对已失效版本的 token 再次调用退出接口不会报错，版本号会继续递增。

---

### 5. 获取所有家庭成员

**接口地址**

```
GET /api/users
```

**功能说明**

查询 `user` 表中的全部家庭成员信息（按数据库默认顺序返回，未做分页和排序）。

**请求参数**

无（不需要请求体、不需要 token）。

**成功响应**

```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": 1,
      "name": "张伟",
      "gender": 1,
      "phone": "13800001111",
      "avatar": null,
      "birthTime": "1985-03-12T07:45:00",
      "relation": "父亲",
      "remark": "家庭管理员",
      "createTime": "2026-12-22T17:48:25",
      "updateTime": "2026-12-22T17:48:25"
    },
    {
      "id": 2,
      "name": "李娜",
      "gender": 2,
      "phone": "13900002222",
      "avatar": null,
      "birthTime": "1987-08-23T14:20:00",
      "relation": "母亲",
      "remark": null,
      "createTime": "2026-12-22T17:48:25",
      "updateTime": "2026-12-22T17:48:25"
    }
  ]
}
```

**`data` 数组元素字段说明**

| 字段 | 类型 | 说明 |
|---|---|---|
| id | long | 家庭成员 ID |
| name | string | 姓名 |
| gender | int | 性别：0-未知，1-男，2-女（注册接口只会写入 1/2） |
| phone | string / null | 手机号，可为空 |
| avatar | string / null | 头像 URL，注册后为 `null`，登录后可修改（修改接口待实现） |
| birthTime | string / null | 出生年月日时分，ISO 格式：`yyyy-MM-ddTHH:mm:ss` |
| relation | string / null | 家庭关系，如父亲/母亲/儿子/女儿 |
| remark | string / null | 备注 |
| createTime | string | 创建时间，ISO 格式 |
| updateTime | string | 更新时间，ISO 格式 |

**失败响应**

| 场景 | code | message |
|---|---|---|
| 服务器异常 | 500 | 服务器内部错误 |

**说明**

- 该接口返回的是家庭成员资料，不是账号列表；
- 通过注册接口创建的成员会出现在这里；
- 时间字段为 Jackson 默认 ISO 格式，如需 `yyyy-MM-dd HH:mm:ss`，需要后端另行配置。

---

## 四、数据模型附录

### Account（账号表 `account`，不直接对外返回）

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键 |
| phone | varchar(20) | 手机号，唯一，登录账号 |
| password | varchar(100) | 密码（当前明文） |
| user_id | bigint / null | 关联的家庭成员 ID，注册时创建成员并回填 |
| token_version | int | token 版本号，默认 0，退出登录时 +1 |
| create_time | datetime | 创建时间 |
| update_time | datetime | 更新时间 |

### User（家庭成员表 `user`）

字段见上文“获取所有家庭成员”的字段说明；注册接口会写入 name、gender、phone、birth_time、relation、remark，**不写 avatar**（注册后为 `null`，登录后可通过头像修改接口更新）。

---

## 五、调用示例

### 注册（curl）

```bash
curl -X POST http://127.0.0.1:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{
    "name": "张伟",
    "gender": 1,
    "phone": "13800138000",
    "password": "abc123456",
    "birthTime": "1985-03-12T07:45:00",
    "relation": "父亲",
    "remark": "家庭管理员"
  }'
```

### 登录（curl）

```bash
curl -X POST http://127.0.0.1:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"phone":"13800138000","password":"abc123456"}'
```

### 用 token 获取当前用户（curl）

```bash
curl http://127.0.0.1:8080/api/auth/me \
  -H 'Authorization: Bearer <登录返回的 token>'
```

### 退出登录（curl）

```bash
curl -X POST http://127.0.0.1:8080/api/auth/logout \
  -H 'Authorization: Bearer <登录返回的 token>'
```

### 查询家庭成员（curl）

```bash
curl http://127.0.0.1:8080/api/users
```

### Postman / Apifox 配置

1. Method：`POST`
2. URL：`http://127.0.0.1:8080/api/auth/register`
3. Headers：`Content-Type: application/json`
4. Body → raw → JSON：

```json
{
  "name": "张伟",
  "gender": 1,
  "phone": "13800138000",
  "password": "abc123456",
  "birthTime": "1985-03-12T07:45:00",
  "relation": "父亲",
  "remark": "家庭管理员"
}
```

---

## 六、当前未实现的接口

以下能力尚未开发，文档中暂不提供：

- 资料编辑（修改姓名、性别、出生时间等）；
- 头像修改接口（`user` 表已有 `avatar` 字段，用户登录后可修改，接口待实现）；
- 全局 JWT 鉴权拦截器（目前仅 `/api/auth/me` 校验 token，其他接口未强制）；
- 家庭成员的增删改、分页查询。

---

## 七、常见问题

**Q：注册成功后有姓名、性别，但没有头像？**

A：注册不填写头像，`user.avatar` 为 `null`；`user` 表已经预留 `avatar` 字段，等登录功能完成后，用户可以通过头像修改接口更新自己的头像（该接口待实现）。

**Q：错误时 HTTP 状态码为什么是 200？**

A：项目统一通过 `Result.code` 表达业务状态，HTTP 层保持 200，前端请读取响应体 `code`。

**Q：注册成功返回了什么？**

A：只返回 `code=200, message=success, data=null`。注册接口不返回 token 和用户资料；登录态和用户资料请使用 `/api/auth/login` 和 `/api/auth/me`。

**Q：登录返回的 token 怎么用？**

A：登录成功后拿到 `data`（token 字符串），后续请求放到请求头：`Authorization: Bearer <token>`。目前 `/api/auth/me` 会校验 token；其他接口暂未强制校验。

**Q：token 有效期多久？**

A：默认 **30 天**（43200 分钟），登录一次可以长期保持登录。如需调整，修改环境变量 `JWT_EXPIRE_MINUTES`（单位：分钟）；退出登录会立即让该账号的旧 token 失效。

**Q：退出登录后旧 token 还能用吗？**

A：不能。退出接口会把 `account.token_version` 加 1，旧 token 里的版本号不再匹配，访问 `/api/auth/me` 会返回 `401 token 已失效，请重新登录`。重新登录即可获得新 token。

**Q：密码为什么是明文？**

A：按当前开发阶段要求暂未加密；生产环境必须改为 BCrypt 等加盐哈希。

**Q：注册时手机号已存在怎么办？**

A：接口返回 `code 400、message 手机号已注册`，不会创建任何数据（事务回滚）。
