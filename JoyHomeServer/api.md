# JoyHomeServer 接口文档

- 版本：v1.13（2026-12-24）
- 服务名称：JoyHomeServer
- 默认端口：`8080`（本地调试也可用 `18081`）
- Base URL（本地）：`http://127.0.0.1:8080`
- Base URL（远程，示例）：`http://<服务器IP>:8080`
- 请求/响应数据格式：JSON（`Content-Type: application/json`）
- 字符编码：UTF-8
- 注册、登录接口无需登录；成员列表、家庭空间、邀请、`/api/auth/me`、`/api/auth/logout`、`/api/users/me`、`/api/users/me/avatar`、在线状态 HTTP 接口和 WebSocket 握手都需要 `Authorization: Bearer <token>`。

---

## 一、接口总览

| 序号 | 方法 | 路径 | 说明 | 需要登录 | 请求体 | 返回 |
|---|---|---|---|---|---|---|
| 1 | POST | `/api/auth/register` | 完整注册（姓名、性别、手机号、密码等），只返回成功状态 | 否 | JSON | `null` |
| 2 | POST | `/api/auth/login` | 手机号 + 密码登录，返回 token 字符串 | 否 | JSON | `String`（token） |
| 3 | GET | `/api/auth/me` | 用 JWT 获取当前用户资料 | 是（Bearer token） | 无 | `User` |
| 4 | GET | `/api/auth/ip-location` | 获取当前设备 IP 属地 | 是（Bearer token） | 无 | `IpLocation` |
| 5 | POST | `/api/auth/logout` | 退出登录，使当前账号所有 token 失效 | 是（Bearer token） | 无 | `null` |
| 6 | GET | `/api/users` | 获取当前家庭成员信息 | 是（Bearer token） | 无 | `User[]` |
| 7 | PUT | `/api/users/me` | 修改当前登录成员的资料 | 是（Bearer token） | JSON | `User` |
| 8 | POST | `/api/users/me/avatar` | 上传当前登录成员的头像图片 | 是（Bearer token） | multipart 文件 | `String`（头像地址） |
| 9 | POST | `/api/presence/heartbeat` | 上报在线心跳，返回当前在线成员 ID 列表（兼容/调试用） | 是（Bearer token） | JSON | `PresenceSnapshot` |
| 10 | POST | `/api/presence/offline` | 主动下线（兼容/调试用） | 是（Bearer token） | JSON | `null` |
| 11 | WS | `/api/presence/ws` | 在线状态长连接，实时推送在线成员变化（客户端主用） | 是（握手 Bearer token） | 文本消息 | 文本消息 |
| 12 | GET | `/api/family/me` | 获取当前家庭空间、成员和关系 | 是（Bearer token） | 无 | `FamilyOverview` |
| 13 | POST | `/api/family` | 创建家庭空间；已有家庭时返回已有空间 | 是（Bearer token） | JSON | `FamilyOverview` |
| 14 | POST | `/api/family/invitations` | 生成 7 天有效的邀请码 | 是（Bearer token） | JSON | `FamilyInvitation` |
| 15 | POST | `/api/family/invitations/{code}/accept` | 使用邀请码加入家庭并建立双向关系 | 是（Bearer token） | 无 | `null` |
| 16 | GET | `/api/family/invitations/pending` | 获取当前账号待确认的家庭邀请 | 是（Bearer token） | 无 | `FamilyInvitation[]` |
| 17 | PUT | `/api/family/relationships/{targetUserId}` | 修改当前账号与指定家庭成员的关系，并同步更新反向关系 | 是（Bearer token） | JSON | `null` |

创建邀请码时，`relationToInviter` 从邀请人的角度填写。例如邀请父亲时填写 `父亲`，含义是“对方是我的父亲”；对方确认后，邀请人看到对方是“父亲”，对方看到邀请人是“儿子”或“女儿”。

`GET /api/family/me` 返回的 `FamilyOverview` 还包含 `currentUserId` 和 `relationships` 字段。`relationships` 是家庭关系图的有向边列表，客户端可据此将父辈放在上方、子辈放在下方。

### 修改家庭关系

```http
PUT /api/family/relationships/123
Authorization: Bearer <token>
Content-Type: application/json

{"relation":"父亲"}
```

接口会保存当前账号到目标成员的关系，同时根据当前账号性别写入目标成员看到的反向关系。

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
| inviteCode | string | 否 | 家人提供的邀请码；填写后会形成待确认邀请，登录后在家庭页确认加入 |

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
- 注册成功后，该成员会出现在自己的默认家庭中；填写邀请码时会先形成待确认邀请，确认后加入邀请人的家庭；
- 注册**不填写头像**，新建成员的 `avatar` 为空（`null`），用户登录后可通过 `PUT /api/users/me` 更新头像；
- 注册成功只返回 `code=200, message=success, data=null`，不返回 token 和用户资料；
- 当前密码为**明文存储**，仅用于开发阶段，生产环境应改为 BCrypt 等加盐哈希。

---

### 2. 登录

**接口地址**

```
POST /api/auth/login
```

**功能说明**

手机号 + 密码登录。校验通过后签发 JWT，并使该账号此前签发的 token 立即失效，接口只返回新 token 字符串；用户资料请用该 token 调用 `/api/auth/me` 获取。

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
- 同一账号只允许一个有效登录会话；再次登录会递增 `account.token_version`，使其它设备上的旧 token 立即失效，并关闭该账号的旧在线连接；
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

### 4. 获取当前设备 IP 属地

**接口地址**

```
GET /api/auth/ip-location
```

接口从当前请求中读取设备 IP。局域网或回环地址返回 `局域网`；公网城市需要部署本地 GeoIP 数据库或接入经授权的地理服务，当前未向第三方发送 IP。

**成功响应**

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "ip": "172.20.10.3",
    "city": "",
    "displayName": "局域网"
  }
}
```

---

### 5. 退出登录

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
- 退出登录会同时清除该成员的在线状态（所有设备立即显示离线）；
- 已被新登录淘汰的旧 token 不能再调用退出接口；只有当前有效 token 可以退出并递增版本号。

---

### 5. 获取当前家庭成员

**接口地址**

```
GET /api/users
```

**功能说明**

根据当前账号所属家庭返回成员信息；需要在请求头携带当前有效 token。

**请求参数**

无请求体；需要 `Authorization: Bearer <token>`。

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
| avatar | string / null | 服务端生成的头像访问地址；通过 `POST /api/users/me/avatar` 上传图片 |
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

### 6. 修改当前用户资料

**接口地址**

```
PUT /api/users/me
```

**功能说明**

修改当前登录账号关联的家庭成员资料，可修改姓名、性别、头像、出生时间、家庭关系和备注，成功后返回更新后的完整资料。本接口为**整体覆盖式**修改：请求体中未传或传 `null` 的可选字段会被清空，客户端应一次性提交完整的资料表单。

**请求头**

| 名称 | 是否必填 | 值 |
|---|---|---|
| Content-Type | 是 | `application/json` |
| Authorization | 是 | `Bearer <token>` |

**请求参数（Body）**

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| name | string | 是 | 真实姓名，长度 1–50，前后空格会被去除 |
| gender | int | 是 | 性别：1-男，2-女（不接受 0 或其它值） |
| avatar | string | 否 | 服务端生成的头像访问地址；图片请先通过 `POST /api/users/me/avatar` 上传 |
| birthTime | string | 否 | 出生年月日时分，ISO 格式：`yyyy-MM-ddTHH:mm:ss`；`null` 表示清除 |
| relation | string | 否 | 家庭关系，长度 ≤ 20；空串或 `null` 表示清除 |
| remark | string | 否 | 备注，长度 ≤ 255；空串或 `null` 表示清除 |

**请求示例**

```json
{
  "name": "张伟",
  "gender": 1,
  "avatar": "https://cdn.example.com/avatar/1.png",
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
  "data": {
    "id": 1,
    "name": "张伟",
    "gender": 1,
    "phone": "13800001111",
    "avatar": "https://cdn.example.com/avatar/1.png",
    "birthTime": "1985-03-12T07:45:00",
    "relation": "父亲",
    "remark": "家庭管理员",
    "createTime": "2026-12-22T17:48:25",
    "updateTime": "2026-12-23T18:20:00"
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
| 账号未关联家庭成员 | 400 | 账号未关联家庭成员 |
| name 为空或只有空格 | 400 | 真实姓名不能为空 |
| name 超过 50 个字符 | 400 | 真实姓名长度不能超过50 |
| gender 不是 1 或 2 | 400 | 性别只能为1（男）或2（女） |
| avatar 超过 255 个字符 | 400 | 头像地址长度不能超过255 |
| relation 超过 20 个字符 | 400 | 家庭关系长度不能超过20 |
| remark 超过 255 个字符 | 400 | 备注长度不能超过255 |
| 关联的成员记录不存在 | 404 | 家庭成员不存在 |
| 请求体不是合法 JSON / 日期格式错误 | 400 | 请求参数格式错误 |
| 未捕获的服务器异常 | 500 | 服务器内部错误 |

**业务说明**

- 只能修改**自己的**资料，`id` 由 token 解析得出，不能指定修改其他成员；
- `phone`（手机号）是登录账号，**不可**通过本接口修改；
- 头像图片通过 `POST /api/users/me/avatar` 上传，服务端保存文件并返回地址；`PUT /api/users/me` 只接收该地址用于整体保存资料；
- `updateTime` 由数据库自动更新。

---

### 7. 上传当前用户头像

**接口地址**

```
POST /api/users/me/avatar
```

**功能说明**

客户端选择图片后以 multipart 文件上传。服务端限制单张图片最大 5MB，支持 JPG、PNG、WEBP、GIF；图片会被保存到服务端头像目录，文件名由服务端随机生成，数据库只保存访问地址。

**请求头**

| 名称 | 是否必填 | 值 |
|---|---|---|
| Authorization | 是 | `Bearer <token>` |
| Content-Type | 是 | `multipart/form-data` |

**表单字段**

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| file | file | 是 | JPG、PNG、WEBP 或 GIF 图片，最大 5MB |

**成功响应**

```json
{
  "code": 200,
  "message": "success",
  "data": "http://<服务器IP>:8080/api/users/avatar/<随机文件名>.jpg"
}
```

上传成功后服务端会直接更新当前用户的 `avatar` 字段，客户端不需要手动填写 URL。再次上传会删除旧头像文件。

---

### 8. 上报在线心跳

**接口地址**

```
POST /api/presence/heartbeat
```

**功能说明**

客户端处于前台时定时调用（建议每 2 秒一次）。服务端记录「成员 + 设备」的最后心跳时间，并返回当前在线成员 ID 列表。客户端不需要再单独轮询成员列表来获取在线状态。

**请求头**

| 名称 | 是否必填 | 值 |
|---|---|---|
| Content-Type | 是 | `application/json` |
| Authorization | 是 | `Bearer <token>` |

**请求参数（Body）**

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| deviceId | string | 否 | 客户端设备标识（建议 UUID，首次启动生成并持久化）。同账号多设备时用于区分心跳来源；为空时按 `unknown` 处理 |

**请求示例**

```json
{
  "deviceId": "0b0f6c2e-3d4a-4a8b-9c1d-2e3f4a5b6c7d"
}
```

**成功响应**

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "onlineUserIds": [1, 3],
    "timeoutSeconds": 45
  }
}
```

**响应字段说明**

| 字段 | 类型 | 说明 |
|---|---|---|
| onlineUserIds | long[] | 当前在线成员 ID 列表（与 `GET /api/users` 的 `id` 对应），按 ID 升序 |
| timeoutSeconds | long | 服务端判定离线的超时秒数，默认 5 |

**失败响应**

| 场景 | code | message |
|---|---|---|
| 缺少 Authorization 或不是 `Bearer ` 开头 | 401 | 未登录或 token 缺失 |
| token 无效、过期或已退出 | 401 | token 无效或已过期 / token 已失效，请重新登录 |
| 账号未关联家庭成员 | 400 | 账号未关联家庭成员 |

**业务说明**

- 在线状态保存在服务端内存中（`userId + deviceId → 最后心跳时间`）；
- 超过 `app.presence.timeout-seconds`（默认 5 秒，可用环境变量 `PRESENCE_TIMEOUT_SECONDS` 调整）没有心跳即视为离线；
- 同一账号只保留最近一次登录设备的有效会话；再次登录会让旧设备 token 失效并清除其在线状态；
- 服务重启后内存状态清空，客户端下一次心跳会自动恢复，无需额外处理；
- 当前为单实例内存实现，多实例部署时应改为 Redis 等共享存储。

---

### 9. 主动下线

**接口地址**

```
POST /api/presence/offline
```

**功能说明**

App 切到后台、锁屏或退出登录时调用，立即移除当前设备的心跳记录，让其他成员尽快看到离线状态。系统杀进程、断网等无法调用该接口的情况，由心跳超时（默认 5 秒）兜底。

**请求头**

| 名称 | 是否必填 | 值 |
|---|---|---|
| Content-Type | 是 | `application/json` |
| Authorization | 是 | `Bearer <token>` |

**请求参数（Body）**

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| deviceId | string | 否 | 与心跳使用相同的设备标识；为空时按 `unknown` 处理 |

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
| token 无效、过期或已退出 | 401 | token 无效或已过期 / token 已失效，请重新登录 |
| 账号未关联家庭成员 | 400 | 账号未关联家庭成员 |

**说明**

- 只移除当前 `deviceId` 的心跳，不会让同账号其它设备下线；
- 重复调用不报错。

---

### 10. 在线状态长连接（WebSocket）

**接口地址**

```
ws://<服务器IP>:8080/api/presence/ws?deviceId=<uuid>
wss://<服务器IP>:8080/api/presence/ws?deviceId=<uuid>   （HTTPS 部署时）
```

**握手请求头**

| 名称 | 是否必填 | 值 |
|---|---|---|
| Authorization | 是 | `Bearer <token>` |
| Upgrade | 是 | `websocket`（由 WebSocket 客户端/库自动添加） |

**功能说明**

客户端进入前台时建立连接，连接建立即视为在线；连接断开即离线。服务端在线集合发生变化时，会立即向所有连接推送最新列表，客户端不需要轮询。

**连接参数**

| 参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| deviceId | string | 否 | 本机设备标识，同账号多设备时用于区分；为空按 `unknown` 处理 |

**客户端 → 服务端消息**

| 消息 | 频率 | 说明 |
|---|---|---|
| `ping` | 每 2 秒一次 | 应用层心跳；服务端 4 秒收不到 ping 会关闭连接并广播离线 |
| `offline` | 切后台 / 退出登录时 | 立即下线当前设备并关闭连接 |

**服务端 → 客户端消息**

在线集合变化时推送完整快照：

```json
{
  "onlineUserIds": [1, 3]
}
```

**连接生命周期**

| 场景 | 服务端行为 |
|---|---|
| 握手成功 | 记录该设备在线，立即推送当前在线列表，并广播给其它连接 |
| 收到 `ping` | 刷新该连接的最后活跃时间 |
| 收到 `offline` | 移除该设备并广播，然后关闭连接 |
| 连接关闭 / 异常 | 移除该设备并广播 |
| 连续 4 秒没收到 `ping` | 视为异常断开，关闭连接（关闭码 4000）并广播 |
| 退出登录 | 服务端主动关闭该账号所有连接（关闭码 4001），并清除在线状态 |
| token 无效 / 已退出 | 握手返回 HTTP 401，连接建立失败 |

**说明**

- 在线状态优先由 WebSocket 连接 + 应用层 ping 维护；客户端在 WebSocket 建连失败时每 2 秒调用 `/api/presence/heartbeat` 兜底；
- HTTP 心跳/下线接口保留，方便 curl 调试或其它客户端兼容，状态变化同样会广播给 WebSocket 客户端；
- 服务端每 500ms 扫描一次超时连接；
- 在线状态仍为单实例内存实现，多实例部署需要 Redis 等共享广播。

---

## 四、数据模型附录

### Account（账号表 `account`，不直接对外返回）

| 字段 | 类型 | 说明 |
|---|---|---|
| id | bigint | 主键 |
| phone | varchar(20) | 手机号，唯一，登录账号 |
| password | varchar(100) | 密码（当前明文） |
| user_id | bigint / null | 关联的家庭成员 ID，注册时创建成员并回填 |
| token_version | int | token 版本号，默认 0，每次登录或退出登录时 +1 |
| create_time | datetime | 创建时间 |
| update_time | datetime | 更新时间 |

### User（家庭成员表 `user`）

字段见上文“获取所有家庭成员”的字段说明；注册接口会写入 name、gender、phone、birth_time、relation、remark，**不写 avatar**（注册后为 `null`，登录后可通过 `PUT /api/users/me` 更新，该接口也可修改姓名、性别等其它资料，但不支持改 phone）。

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

### 修改当前用户资料（curl）

```bash
curl -X PUT http://127.0.0.1:8080/api/users/me \
  -H 'Content-Type: application/json' \
  -H 'Authorization: Bearer <登录返回的 token>' \
  -d '{
    "name": "张伟",
    "gender": 1,
    "avatar": "https://cdn.example.com/avatar/1.png",
    "birthTime": "1985-03-12T07:45:00",
    "relation": "父亲",
    "remark": "家庭管理员"
  }'
```

### 上报在线心跳（curl）

```bash
curl -X POST http://127.0.0.1:8080/api/presence/heartbeat \
  -H 'Content-Type: application/json' \
  -H 'Authorization: Bearer <登录返回的 token>' \
  -d '{"deviceId":"test-device-1"}'
```

### 主动下线（curl）

```bash
curl -X POST http://127.0.0.1:8080/api/presence/offline \
  -H 'Content-Type: application/json' \
  -H 'Authorization: Bearer <登录返回的 token>' \
  -d '{"deviceId":"test-device-1"}'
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

- 族谱关系的解除和拖拽式图形编辑；
- 手机号修改（涉及账号唯一性校验，需单独设计验证流程）；
- 家庭空间的切换和多家庭选择器；
- 多实例部署下的在线状态共享/广播（当前为单实例内存 + 本地 WebSocket 连接）。

---

## 七、常见问题

**Q：注册成功后有姓名、性别，但没有头像？**

A：注册不填写头像，`user.avatar` 为 `null`；登录后在客户端编辑资料页选择图片，客户端会调用 `POST /api/users/me/avatar` 上传，服务端保存图片并返回头像地址。

**Q：错误时 HTTP 状态码为什么是 200？**

A：项目统一通过 `Result.code` 表达业务状态，HTTP 层保持 200，前端请读取响应体 `code`。

**Q：注册成功返回了什么？**

A：只返回 `code=200, message=success, data=null`。注册接口不返回 token 和用户资料；登录态和用户资料请使用 `/api/auth/login` 和 `/api/auth/me`。

**Q：登录返回的 token 怎么用？**

A：登录成功后拿到 `data`（token 字符串），后续请求放到请求头：`Authorization: Bearer <token>`。家庭空间、成员列表、邀请、资料和在线状态接口都会校验 token。

**Q：在线状态怎么判定？**

A：App 进入前台时优先与服务端建立 WebSocket 长连接（`/api/presence/ws`），连接建立即在线，断开即离线；服务端在集合变化时立即推送。客户端每 2 秒发送一次 `ping`，服务端 4 秒收不到就判定异常断开，并广播给其他客户端。如果 WebSocket 受代理或网络限制，客户端会每 2 秒调用 HTTP 心跳接口兜底。切后台/退出登录会主动发送 `offline` 并关闭连接，通常 1~2 秒内所有人可见；无心跳超过 5 秒会判定离线。「在线」与 token 是否有效无关，token 只用于识别当前成员身份。

**Q：token 有效期多久？**

A：默认 **30 天**（43200 分钟），登录一次可以长期保持登录。如需调整，修改环境变量 `JWT_EXPIRE_MINUTES`（单位：分钟）；再次登录或退出登录都会立即让该账号的旧 token 失效。

**Q：退出登录后旧 token 还能用吗？**

A：不能。退出接口会把 `account.token_version` 加 1，旧 token 里的版本号不再匹配，访问 `/api/auth/me` 会返回 `401 token 已失效，请重新登录`。重新登录即可获得新 token。

**Q：密码为什么是明文？**

A：按当前开发阶段要求暂未加密；生产环境必须改为 BCrypt 等加盐哈希。

**Q：注册时手机号已存在怎么办？**

A：接口返回 `code 400、message 手机号已注册`，不会创建任何数据（事务回滚）。
