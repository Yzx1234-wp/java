# 完美世界 项目 · AI 启动索引 (PROJECT_AI_NOTE.md)

> 本文件供 AI 助手快速理解项目，避免本机每次重置后重新探索。
> 重置约定：node_modules、target 会被清空；MySQL 服务保留，但库可能需重建。
> 下次启动本项目，请先读本文件，然后直接跑 `start.bat` / `pause.bat`。
> 2026-10-16：整体 UI 已由「吞噬星空」科幻风改版为动漫《完美世界》玄幻风
> （仙古金 + 翠柳青配色、大荒背景图、石昊/柳神等演示数据），后端接口未变。

## 0. 一句话结论
一套「星域登录/注册」全栈 Demo：Spring Boot 后端 + Vue3 前端，MySQL 存储。
启动顺序：MySQL → 建库 → 构建后端 → 起后端(8081) → 装前端依赖 → 起前端(5173)。
已提供 `start.bat` / `pause.bat` 一键启停（GBK 编码，路径基于脚本目录可移动）。

## 1. 项目结构
- `springBootTest/` —— 后端 (Spring Boot 3.4.5 / MyBatis-Plus 3.5.9 / MySQL8 / BCrypt)
  - 启动类：`src/main/java/com/fenglin/springboottest/SpringBootTestApplication.java`
  - 配置：`src/main/resources/application-dev.properties`（端口 8081，数据源 root/123456，库 swallowed_star）
  - 启动建表：`src/main/resources/schema.sql`（**只建表，不建库**）
  - 本地建库建表脚本：`star_user.sql`（根目录，幂等，必须先执行以保证库存在）
  - 构建产物：`target/springBootTest-0.0.1-SNAPSHOT.jar`
- `swallowed-star-vue/` —— 前端 (Vue3 + Vite5)
  - 代理：`vite.config.js` 把 `/api` 代理到 `http://192.168.68.71:8081`
  - 脚本：`npm run dev`(5173) / build / preview / lint / format
  - 依赖锁：`package-lock.json` 存在，可用 `npm ci`

## 2. 本机环境（已验证 2026-10-15）
- Java：OpenJDK 21 (Zulu) ✅ 满足 Spring Boot 3.4.5 需要 17+
- Node：v22.22.2 / npm 10.9.7 ✅
- Maven：不在 PATH；IDEA 装在 **D 盘**，用 IDEA 自带 →
  `D:\IntelliJ IDEA 2024.3.2.2\plugins\maven\lib\maven3\bin\mvn.cmd`
  - `start.bat` 已做多候选路径探测：先试 D 盘已知路径，再扫 `C:\Program Files\JetBrains\IntelliJ IDEA *`、`D:\IntelliJ IDEA *` 等，最后退回项目 `springBootTest/mvnw.cmd`（wrapper 会下载 Maven 3.9.9，README 提示个别环境会损坏，优先用 IDEA Maven）
  - `~/.m2/repository` 已缓存 763M，可离线构建
- MySQL：服务名 `MySQL80`（当前运行中）；客户端
  `C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe`；账号 root / 123456；
  库 `swallowed_star` 初始不存在（需初始化）

## 3. 启动步骤（下次直接跑 start.bat，无需逐步手动）
1. `net start MySQL80`（若已运行忽略）
2. `"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -uroot -p123456 < springBootTest\star_user.sql`（建库+表，幂等）
3. 后端构建：`mvn -DskipTests package`（在 springBootTest 目录；target 被清空需重建）
4. 后端运行：`java -jar target\springBootTest-0.0.1-SNAPSHOT.jar --server.port=8081 --spring.profiles.active=dev`
5. 前端：`cd swallowed-star-vue && npm install && npm run dev`（node_modules 被清空需重装）
- 演示账号：`admin / 123456`（后端首次启动由 DataInitializer 自动创建）

## 4. 常见坑（已写进脚本，这里留给 AI 复盘）
- `schema.sql` 只建表不建库 → 必须先跑 `star_user.sql`，否则后端起不来。
- Maven 不在 PATH → 用 IDEA 自带 Maven 绝对路径（脚本已处理）。
- MySQL 客户端不在 PATH → 脚本用绝对路径。
- node_modules / target 每次重置被删 → 脚本每次重新 install / package。
- 若重置把 `~/.m2` 也清了，首次 `mvn package` 需联网下载依赖。
- 2026-10-21 修复：`start` 里不要再写 `cmd /k "cd /d "%VAR%" && ..."`（引号嵌套会被 cmd 拆碎导致路径报错），
  统一改为 `start "标题" /d "%VAR%" cmd /k "命令"`，已实测前后端窗口工作目录正确。
  同时把 Maven 备选探测从 `FOR /D ... ("路径 通配符")`（带引号不展开）改为 `FOR /F` + `dir /b /ad`。
- 2026-10-21 第二处修复（真凶）：`swallowed-star-vue/node_modules` 可能是**空壳目录**——
  只有 108 个空文件夹、总大小 188K、没有 `.bin\vite.cmd`，`vite/` 里连 `bin` 都没有。
  此时 `npm run dev` 直接报找不到 vite。判定方式：看 `node_modules\.bin\vite.cmd` 是否存在，
  不要只看 `node_modules` 目录是否存在。已用 `npm ci` 重装（135 包，约 2 分钟，现 69M）。
- 2026-10-21 第三处修复：`IF (...)` 块内的 `echo` **不能出现半角括号**，否则报「此时不应有 ...」，
  需改成中文括号或去掉。
- 已把固定 `timeout /t 10` 换成轮询 8081 端口（最多 60s），后端慢启动也不会误判。

## 5. 启停脚本说明
- `start.bat`（GBK）：一键执行上面 1–5，后端/前端各开一个命令行窗口常驻。
- `pause.bat`（GBK）：按端口 8081/5173 杀进程并关闭窗口（保留 MySQL）。
- 路径全部基于 `%~dp0`（脚本所在目录）的相对引用，项目文件夹可整体移动。

## 6. 接口速查
- 基址：`http://192.168.68.71:8081/api`
- GET `/api/auth/me`（带 `Authorization: Bearer <token>`）
- POST `/api/auth/login` `{username,password}` → token
- POST `/api/auth/register` `{username,password}`
- POST `/api/auth/logout`

## 7. 后台管理系统（2026-10-26 新增，2026-11-02 已重构为 2.0，见第 12 节）
首页导航栏右侧新增「后台管理」按钮 → 跳转 `/admin/login`（仅登录、无注册，账号复用 admin/123456）。
登录后进入 `/admin`，对首页「大荒功法库」数据（gongfa 表）做增删改查。
- 前端（与前台会话独立，token 存 `ss_admin_token`）：
  - `src/api/admin.js` 接口层；`src/views/admin/AdminLogin.vue` 登录页；`src/views/admin/AdminIndex.vue` 管理页
  - 路由守卫：无 `ss_admin_token` 访问 `/admin` 会跳 `/admin/login`
- 后端：`controller/AdminController.java`，`/api/admin/gongfa/list|POST|PUT/{id}|DELETE/{id}`，
  全部走 Bearer token 鉴权（复用 TokenStore，未带/失效返回 401）
- 注意：Gongfa 的 JSON 字段名为 `from / rank / desc / hot`（与首页卡片一致），前端提交表单已做映射

## 8. 大荒人物志 · 人物介绍页（2026-10-28 新增）
首页导航由「功法首页 / 十凶宝术 / 剑诀秘藏 / 至尊骨术 / 修行问道」精简为「功法首页 / 人物介绍」，
原四个占位模块删除；点「人物介绍」进入 `/characters`。
- 数据表：`world_character`（schema.sql 启动自动建表），演示人物 12 位由 data.sql `INSERT IGNORE` 幂等灌入
- 后端：`entity/WorldCharacter.java`（JSON 字段 `rank/hot` 映射）、
  `mapper/WorldCharacterMapper.java`、`service/CharacterService(+Impl)`、`controller/CharacterController`
  - 接口：GET `/api/characters/list?keyword&faction&grade&sortBy`、`/factions`、`/grades`、`/hot`、`/{id}`
  - 分级：仙帝/准仙帝/仙王/真仙/尊者；势力按首屏数据自动聚合
- 前端：`src/views/Characters.vue`（金色玄幻风，与登录页同主题：panel 卡片 + 仙古金高亮 + 详情弹层）、
  `src/api/character.js`；路由 `/characters` 有 `ss_token` 守卫，导航复用全局 `.topnav` 样式
- 2026-10-28 已实测：`mvn package` 后重启 8081，人物接口全部返回正常；前端 vite 热更新后 `/characters` 200

## 9. 大荒秘境录 · 秘境首页（2026-10-28 新增）
首页导航现为「功法首页 / 人物介绍 / 秘境首页」三页互跳；点「秘境首页」进入 `/realms`。
- 数据表：`secret_realm`（秘境主表）+ `realm_signup`（报名记录，realm_id+username 唯一限报一次），
  schema.sql 启动自动建表，data.sql 幂等灌入 8 处演示秘境（虚神界/神灵之墓/十凶陨落之地等）
- 后端：`entity/SecretRealm.java`（JSON 字段 `openTime/rank/desc/hot`；`signedCount/signed` 为非表字段查询时填充）、
  `entity/RealmSignup.java`、`mapper/SecretRealmMapper` + `RealmSignupMapper`、`service/RealmService(+Impl)`、
  `controller/RealmController`、`controller/dto/RealmSignupRequest`
  - 接口：GET `/api/realms/list?keyword&grade&sortBy`（token 可选，带 token 返回 signed 标记）、
    `/grades`、`/hot`、`/{id}`、GET `/my`（需登录）、POST `/signup` {realmId}（需登录，校验名额/重复）、
    DELETE `/signup/{realmId}`（取消报名）
  - 等级：仙帝/仙王/真仙/上古；quota=0 表示不限名额
  - 坑：TokenStore 为 ConcurrentHashMap，`getUserId(null)` 会 NPE → controller 解析 token 前必须判空
- 前端：`src/views/Realms.vue`（登录页同款金色玄幻风；卡片含开启时间横幅、名额进度条、报名/取消按钮、详情弹层）、
  `src/api/realm.js`；路由 `/realms` 有 `ss_token` 守卫；Home.vue 与 Characters.vue 导航均已加「秘境首页」
- 2026-10-28 已实测：报名→重复报名拒绝→我的报名→取消报名全链路通过；vite `/realms` 200

## 10. 大荒悬赏榜 · 任务接取页（2026-10-28 新增）
首页导航现为四页互跳：「功法首页 / 人物介绍 / 秘境首页 / 任务接取」；点「任务接取」进入 `/quests`。
- 数据表：`quest`（悬赏主表，grade 等级 + points 积分，等级越高积分越多）
  + `quest_accept`（接取记录，quest_id+username 唯一限接一次，points 留档），
  schema.sql 启动自动建表，data.sql 幂等灌入 10 项演示任务
- 后端：`entity/Quest.java`（JSON 字段 `desc/hot`；`acceptedCount/accepted` 非表字段查询时填充）、
  `entity/QuestAccept.java`、`mapper/QuestMapper` + `QuestAcceptMapper`（含 `sumPoints` 求总积分）、
  `service/QuestService(+Impl)`、`controller/QuestController`、`controller/dto/QuestAcceptRequest`
  - 接口：GET `/api/quests/list?keyword&grade&sortBy`（token 可选，带 token 返回 accepted 标记）、
    `/grades`、`/hot`、`/{id}`、GET `/points`（我的总积分，需登录）、GET `/my`（我的接取，需登录）、
    POST `/accept` {questId}（需登录，接取即发积分、防重复）
  - 等级与积分：仙帝 1000 / 仙王 600 / 真仙 300 / 上古 100（积分存表，排序按积分递降）
- 前端：`src/views/Quests.vue`（登录页同款金色玄幻风；积分高亮、导航栏积分徽章、统计条、
  接取按钮+详情弹层，已接取变翠色）+ `src/api/quest.js`；路由 `/quests` 有 `ss_token` 守卫；
  Home.vue / Characters.vue / Realms.vue 导航均已加「任务接取」
- 2026-10-28 已实测：接取仙帝级 +1000 → 接取上古级 +100（总 1100）→ 重复接取拒绝 →
  我的积分/接取记录正确；未登录浏览正常（token 判空已吸取 realms 模块 NPE 教训）；vite `/quests` 200

## 11. 我的主页 · 修士名帖（2026-10-28 新增）
首页导航现为五页互跳：「功法首页 / 人物介绍 / 秘境首页 / 任务接取 / 我的主页」；点「我的主页」进入 `/profile`。
- **不新建表**：全部由 star_user + quest_accept + realm_signup + quest + secret_realm 聚合而来
- 后端：`controller/dto/ProfileVO.java`（summary 聚合 VO：账号/总积分/境界/成就/动态）、
  `service/ProfileService(+Impl)`、`controller/ProfileController`
  - 接口（全部需登录，未登录 401）：GET `/api/profile/summary`（总览：总积分、任务/秘境数、
    修炼境界 tier（凡人→搬血→…→仙帝共 17 阶，按总积分定位并给进度）、8 枚成就徽章 badges、
    修炼动态 activities（任务+秘境合并时间线最近 12 条））、GET `/quests`（我的任务明细含接取时间与留档积分）、
    GET `/realms`（我的秘境明细含报名时间与开启时间）
- 前端：`src/views/Profile.vue`（登录页同款金色玄幻风；名帖卡+统计条+境界进度条+成就徽章墙
  （未点亮灰显）+ 任务/秘境/动态三页签列表）+ `src/api/profile.js`；路由 `/profile` 有 `ss_token` 守卫；
  Home/Characters/Realms/Quests 四页导航均已加「我的主页」
- 2026-10-28 已实测：summary 返回总积分 1100 / 铭纹境 66.7% / 4 枚徽章点亮；报名秘境后
  动态时间线正确合并；未登录 401；vite `/profile` 200

## 12. 后台管理控制台 2.0（2026-11-02 重构）

原后台只有「功法管理」单页，且存在多处不可用/缺陷，本次整体重构：

### 修复的原有缺陷
- 重名新增/修改会直接 500（Spring 默认错误页）→ 新增 GlobalExceptionHandler，
  唯一键冲突翻译成「xx名称「yy」已存在，请换一个」等友好提示
- 品阶评分量纲错误：数据实际是 0-10，旧表单却让填 0-100 → 统一为 0-10（步进 0.1）
- 任何注册用户拿到自己的 token 都能调 /api/admin/* → 新增 AdminGuard 管理员白名单
  （application.properties 的 admin.allow-users，默认 admin），非管理员返回 403
- 后台页内容超高无法滚动（body overflow:hidden）→ .adm-content 自带滚动容器

### 后端新增（全部在 /api/admin/*，均需管理员 Bearer token）
- `common/GlobalExceptionHandler`：唯一键/约束/参数/兜底异常统一翻译
- `service/AdminGuard`：token 校验 + 管理员白名单（401/403）
- `common/Validators`：表单校验小工具；`controller/dto/IdsRequest|PasswordRequest|AdminUserVO`
- AdminController（功法）：list/categories/create/update/delete/batch-delete/toggle-hot，
  新增前先查重名（409），评分 0-10 校验
- AdminCharacterController（人物）：同上 CRUD，字段为 description（不是 desc！）
- AdminRealmController（秘境）：CRUD + GET /{id}/signups + DELETE /signups/{signupId}，
  删除秘境时连带清理 realm_signup
- AdminQuestController（悬赏）：CRUD + GET /{id}/accepts + DELETE /accepts/{acceptId}，
  删除任务时连带清理 quest_accept
- AdminUserController（修士账号）：list（含积分/接取数/报名数聚合）、PUT /{id} 改昵称、
  PUT /{id}/password 重置密码、DELETE /{id} 删账号（连带报名/接取记录，管理员账号禁删）
- AdminOverviewController：GET /me（当前管理员）、GET /overview（各模块计数、
  分类/等级分布、最近 8 条报名与接取动态）
- Mapper 新增：RealmSignupMapper.countByUser、QuestAcceptMapper.statsByUser
- 配置：application.properties 增加 `admin.allow-users=admin`

### 前端重构（swallowed-star-vue）
- 路由：/admin 变为布局路由（AdminLayout.vue），子路由
  /admin/dashboard|gongfa|characters|realms|quests|users；守卫校验 ss_admin_token
- 删除旧 AdminIndex.vue；AdminLogin.vue 登录后调 /admin/me 校验权限（非管理员 403 提示）
- `src/api/admin.js` 重写：crud() 工厂 + isAuthError；401/403 统一跳登录页
- 通用件：views/admin/components/{AdminTable,AdminFormModal,AdminConfirm,AdminRecordModal}.vue、
  composables/useCrudPage.js、admin.css（adm- 前缀样式）
- 六个页面：Dashboard（概览+分布条+动态流）、GongfaManage、CharacterManage、
  RealmManage（含报名记录弹窗+撤销）、QuestManage（含接取记录弹窗+撤销）、
  UserManage（改昵称/重置密码/删账号）
- 表格支持多选批量删除、热门一键切换、排序下拉、客户端分页

### 2026-11-02 已实测
- mvn package 后重启 8081：全模块 CRUD/重名 409/校验 400/越权 403/记录撤销 全部 curl 通过
- vite build + eslint 通过；headless Chrome 实测六个页面渲染、
  新增→重名拦截→编辑→删除→报名记录→改昵称→退出登录 全链路 UI 通过
- 注意：本机沙箱环境变量 SERVER__PORT 会覆盖端口，手工起后端务必带 `--server.port=8081`

## 13. 人物页改版 + 人物头像（2026-11-02）

### 天骄榜位置调整
- Characters.vue 主体改为两栏 `.char-body`：左侧人物列表（minmax(0,1fr)）+ 右侧天骄榜
  （`.rank-side` 300px，`position:sticky; top:96px`，超高自带滚动）
- ≤1080px 时榜单折叠到列表上方（order:-1），榜单两列；≤640px 榜单单列
- 榜单行改为紧凑两行式：名次/头像/姓名+境界/评分 一行 + 底部实力条（flex-wrap 全宽）

### 人物头像
- AI 生成了 22 张水墨/厚涂仙侠风半身头像（1024²），Python Pillow 批量裁掉底部水印、
  居中裁方后压缩为 360² JPG，存于 `swallowed-star-vue/public/avatars/*.jpg`
  （原始大图在 C:/WorkBuddyTmp/avatars_raw，处理脚本 C:/WorkBuddyTmp/make_avatars.py）
- DB：world_character 新增 `avatar VARCHAR(255)`；schema.sql 已含该列；
  老库迁移 + 22 人头像路径回填在 `config/DataInitializer.migrateCharacterAvatarColumn()`（幂等，
  注意 data.sql 阶段执行早于 CommandLineRunner，勿把依赖新列的 UPDATE 放进 data.sql）
- 前端：人物卡/天骄榜/详情弹层支持 `<img class="glyph img">`，无 avatar 时回退卡面图标；
  后台人物管理表格「图标」列改为头像缩略图（.adm-avatar），表单新增「头像图片路径」字段
- 验证：mvn 重启后 rank/list 接口返回 avatar；无头 Chrome 实测宽屏榜单在右、
  窄屏折叠在上、32 处头像全部加载、详情弹层头像正常；vite build 通过

## 14. 人物页布局微调（2026-11-02 第三次）
- 内容区上限 1120 → 1720（题头/筛选/主体同步加宽），天骄榜贴内容区最右
- 人物列表固定 3 列（原 auto-fill 最小 300 只能排 2 列）：≥1201px 3 列、
  1081–1200px 2 列、≤1080px 榜单折叠到上方后恢复 3 列、≤860px 2 列、≤640px 1 列
- 无头 Chrome 实测 1500/1920/1366/1000/700 五档宽度：均无横向滚动，
  1500/1366 榜单右缘距视口仅 28px（≈贴边），1920 因容器上限居中余 105px

## 15. 人物头像换版 · 动画风（2026-11-02 第四次）
- 用户反馈原水墨厚涂风不符合《完美世界》动画，全部 22 张按 3D CG 国漫动画画风
  （动画同款：石昊黑发高马尾金纹战袍、火灵儿红裙火凤、柳神绿衣柳枝等）重新生成，
  原图存 C:/WorkBuddyTmp/avatars_anime，处理脚本 make_avatars_anime.py（按文件名时间戳映射）
- 仍走 裁底部水印9% -> 居中裁方 -> 360px JPG 流程，原地覆盖 public/avatars/*.jpg，
  DB avatar 路径未变、无后端改动；无头浏览器复测 32 处图片全部加载、详情弹层正常
- 提示：浏览器可能缓存旧图，需 Ctrl+F5 强刷

## 16. 积分规则改造 · 后台点「完成」才加积分（2026-11-09）

> 本节取代第 9/10 节里「报名/接取即发积分」的旧描述。

### 新规则
- 接取任务 / 报名秘境后记录为「待完成」（PENDING），**不加分**；
- 后台「悬赏任务 / 秘境管理」的记录弹窗里点「完成」→ 记录变「已完成」（COMPLETED），
  并按任务/秘境**当前配置积分**发放；点「撤销完成」回到待完成并收回积分；
- 总积分 = 已完成任务积分 + 已完成秘境积分（此前秘境不发积分，本次给 secret_realm 新增 points）；
- 待完成记录用户可自行取消；已完成记录用户不可取消（报错提示找管理员）。

### 数据结构（老库迁移在 schema.sql 第 9 节，information_schema+PREPARE 幂等补列）
- ⚠ 迁移放在 schema.sql 而不是 DataInitializer：data.sql 的秘境种子已带 points 列，必须先补列后灌数据；
- quest_accept / realm_signup 新增 status(PENDING/COMPLETED)、completed_at、completed_by；realm_signup 另有 points 快照；
- secret_realm 新增 points；老库补列时按等级回填 仙帝1000/仙王600/真仙300/上古100；
- 存量归一：旧 quest_accept 全部置 COMPLETED（保住已发积分），旧 realm_signup 置 COMPLETED 且 points=0（历史从没发过）→ 升级后总积分不凭空增减。

### 后端
- 新接口（管理员 token）：POST /api/admin/quests/accepts/{id}/complete | /revert、
  POST /api/admin/realms/signups/{id}/complete | /revert（重复完成 409，积分按当前配置发放并回写记录）；
- 计分口径：QuestAcceptMapper/RealmSignupMapper 的 sumPoints 只统计 COMPLETED；
  GET /api/quests/points 现返回 points=任务+秘境总积分（附 questPoints/realmPoints，供各页导航积分徽章）；
- 实体新增非表字段：Quest.completed/completedCount、SecretRealm.completed/completedCount；
  ProfileVO 新增 questDoneCount/realmDoneCount、Activity.status；
- 接取/报名接口返回 pendingPoints（待发积分，不是到账）。

### 前端
- 后台：AdminRecordModal 重写（列 format / type:status|points 胶囊、完成/撤销完成按钮、busyId 防连点、
  顶部提示与「共 X 条 · 已完成 Y · 待完成 Z」汇总，弹窗加宽 lg）；QuestManage/RealmManage 记录弹窗接入，
  列表加完成数，秘境表单加「通关奖励积分」；Dashboard 加「待完成审核」卡片；
- 前台：Quests/Realms 接取/报名不再即时加分，卡片显示「⏳ 待后台确认」，已完成显示「✓ 已完成 · +N」且按钮禁用；
  统计条改「我的积分·已完成 / 待后台确认」；Profile 任务/秘境/动态列表显示状态与完成时间，仅已完成显示积分；
- 顺带修复旧 bug：Profile.vue 的 activities 未定义导致「修炼动态」页签恒空。

### 已实测（2026-11-09）
- mvn package 重启 8081：curl 全链路通过——接取→积分不变→后台完成→+300→重复完成 409→已完成取消被拒→
  撤销完成→积分回退；秘境报名→完成→总积分 4100→5100→撤销→4100；
- vite build + eslint 通过（仅 4 条历史 warning）；无头 Chrome(CDP) 实测 5 个页面与记录弹窗渲染，控制台零告警；
- 注意：本机沙箱环境变量 SERVER__PORT 会覆盖端口，手工起后端务必带 `--server.port=8081`。

## 17. 修炼境界 · 问道台（2026-11-16 新增，境界与积分彻底解耦）

首页导航现为六页互跳：「功法首页 / 人物介绍 / 秘境首页 / 任务接取 / 修炼境界 / 我的主页」；
点「修炼境界」进入 `/cultivation`（有 `ss_token` 守卫）。六项导航在 ≤1280px 时隐藏时钟并收窄菜单项（style.css）。

### 设计：境界怎么涨（不靠积分）
- 修为来源只有两个，全部与积分无关：
  1. **参悟典籍**：研读 gongfa 库典籍，按品阶得修为（绝世 200 / 绝顶 150 / 一流 110 / 上乘 80 / 中乘 55），
     **每部典籍一生只能参悟一次**（29 部上限，unique key username+gongfa_id）；
  2. **打坐吐纳**：30 秒冷却，每次 +（24 + 境界×6）修为，是可持续的日常积累。
- **境界不自动上涨**：本境修为积满（各境所需 80→1920 递增，仙帝为顶）后，
  必须本人点「冲击境界」**渡劫**；
- 渡劫成功率 = 60% + 已参悟功法数 × 2%（上限 92%），成功晋下一境（溢出修为结转）；
  失败不跌境界但修为折损 25%，可再蓄力重冲。
- 「我的主页」的境界进度条同步改为这套修为口径（ProfileVO.Tier 新增 exp/need/remain/top），
  积分再多境界也不会自动变，个人主页有「去问道台修行」入口。

### 数据结构（schema.sql 第 10 节，启动幂等建表，无需迁移）
- `user_cultivation`：username 唯一；realm_index（0=搬血…17=仙帝）、exp（本境修为）、
  total_exp（累计）、breakthrough_count、fail_count、last_meditate_at（吐纳冷却）；
- `gongfa_comprehend`：参悟记录，uk(username, gongfa_id) 保证一部典籍只参悟一次；
- `cultivation_log`：参悟/吐纳/突破/失败留痕（type：COMPREHEND/MEDITATE/BREAKTHROUGH/FAIL）。

### 后端（全部 /api/cultivation/*，均需登录；TokenStore 判空教训已吸取）
- `common/CultivationLadder`：十八境阶梯、need 阈值、修为收益、成功率公式（唯一事实源）；
- `entity/UserCultivation|GongfaComprehend|CultivationLog` + 三个 Mapper（纯 BaseMapper）；
- `service/CultivationService(+Impl)`、`controller/CultivationController`：
  - GET `/overview`（境界/修为/成功率/十八境 ladder/可参悟典籍列表一次带全）；
  - POST `/comprehend` {gongfaId}（防重复参悟）、POST `/meditate`（冷却校验）、
    POST `/breakthrough`（修为不足/最高境均友好报错）；
  - GET `/logs?limit=`（修炼记录）。
- 注意：DATETIME 秒级截断会让冷却多算 1 秒，cooldownLeft 已 clamp 到冷却总时长。

### 前端
- `src/api/cultivation.js`、`src/views/Cultivation.vue`（金色玄幻风：
  境界主盘（大字境界 + 修为进度条 + 渡劫按钮呼吸光效 + 成功率）、修炼两法卡、
  参悟典籍网格（品阶筛选 + 只看未参悟）、十八境阶梯（done/current/locked 三态）、修炼记录时间线；
  渡劫成功整卡金光闪烁 + toast）；
- 路由 `/cultivation`；Home/Characters/Realms/Quests/Profile 五页导航均插入「修炼境界」；
- Profile.vue 修炼境界区块文案改为修为口径（修为圆满时提示可渡劫）。

### 已实测（2026-11-16）
- mvn package 重启 8081：curl 全链路通过——参悟《原始真解》+200 → 重复参悟被拒 →
  渡劫成功晋「洞天境」（结余修为 120 结转）→ 吐纳 +30 → 冷却内再吐纳被拒 →
  logs/overview 正确；未登录 401；admin 积分 4100 但境界只到洞天（积分与境界解耦验证通过）；
- vite build + eslint 通过；无头 Chrome 实测 `/cultivation` 与 `/profile` 渲染正常
  （截图 C:/Users/Administrator/AppData/Local/Temp/cult.png）；
- 无头 Chrome + CDP 真实交互实测（node uitest.mjs，Runtime.evaluate 点击）：
  参悟《以身为种》修为 150→350、卡片转「已参悟」；吐纳 +30 且按钮进入「冷却 28s」；
  渡劫随机失败 → 修为 380→285（-95）并写入失败记录；品阶「绝世」5 张 → 勾选「只看未参悟」剩 3 张；
  修炼记录 6 条时间线正常；1024px 下 scrollWidth=innerWidth（无横向溢出）；控制台 JS 异常 0。

## 18. 后台管理 2.1 · 新增「修炼境界」模块（2026-11-16）

后台从六模块扩为七模块，侧边栏在「悬赏任务」与「修士账号」之间新增「修炼境界」。

### 后端（/api/admin/cultivations/*，均走 AdminGuard 管理员校验）
- `AdminCultivationController` + `controller/dto/AdminCultivationVO`：
  - GET `/list?keyword=`：全部账号 + 修炼档案聚合（未入门按「搬血 · 修为 0」展示，
    profiled=false）；字段含 realmIndex/realmName/exp/need/progress/totalExp/
    comprehendCount/breakthroughCount/failCount/lastMeditateAt/updatedAt；
  - PUT `/{username}` body {realmIndex, exp}：演示纠错用，校验 0-17 与 0-999999，
    调整后**回读档案**（DB ON UPDATE 刷新后的 updated_at 才准确），并写入
    cultivation_log（type=ADMIN ·「天道法则变动」）；
  - POST `/{username}/reset`：删除 user_cultivation + gongfa_comprehend + cultivation_log
    （境界归零，**积分不受影响**）。
- `GongfaComprehendMapper` 新增 countByUser（各账号参悟数）/ countAll（全站累计）。
- `AdminOverviewController` 概览新增：cultCount（已入门修士数）、totalComprehend、totalBreakthrough、
  totalFail、cultByRealm（十八境分布，仅列有人数的境界）。

### 前端
- `views/admin/CultivationManage.vue`（新页）：账号/昵称/当前境界胶囊/本境修为/参悟典籍/
  破境/渡劫失败/累计修为/最近变动 + 操作「调整境界（弹窗 select 十八境 + 数字修为）」「重置修炼（危险确认）」；
- `api/admin.js` 新增 cultivationApi；路由 `/admin/cultivations`；AdminLayout 菜单加项（图标 火苗）并标注 v2.1 · 七模块；
- `Dashboard.vue`：修士数据统计行改为 账号/已入门修士/累计参悟/成功破境/待审核/累计积分，
  新增整行「修士境界分布」面板（十八境 190px 多列紧凑条状图，空态提示去前台参悟）、
  快捷入口新增「修炼境界」；
- 前台 Cultivation.vue 修炼记录新增 ADMIN 类型图标（⚖️），后台调整可在修炼记录时间线看到。

### 已实测（2026-11-16）
- curl：list（admin 洞天/285/2 参悟）→ adjust 到尊者 exp100（progress 26.3）→ overview
  cultCount/totalComprehend/totalBreakthrough/cultByRealm 正确 → reset（profiled=false、境界归零）→
  adjust 回洞天 285（updatedAt 已刷新）→ 前台 logs 出现「天道法则变动」记录；
- 前端 eslint 0 error、vite build 通过；无头 Chrome 实测后台两页：侧边栏七项齐全、
  列表 1 行数据、概览新增统计与境界分布面板渲染正常
  （截图 outputs/后台-修炼境界管理.png、outputs/后台-概览境界分布.png）。

## 19. 商店兑换 · 大荒宝库（2026-11-16 新增，积分体系接入消耗）

导航增至七项：功法首页 / 人物介绍 / 秘境首页 / 任务接取 / **商店兑换** / 修炼境界 / 我的主页。

### 规则
- 用**积分**兑换四类商品：丹药 / 法宝 / 武器 / 高级功法（共 24 件种子商品，全部《完美世界》主题）；
- **积分口径升级为钱包制**：`可用积分 = 累计获得（任务+秘境已完成发放） - 商店兑换消耗`；
  shop_order 表即消耗账本，quest_accept / realm_signup 的发放逻辑不动；
- 「我的主页」「任务页」的积分徽章同步改为可用口径；成就徽章仍按**历史累计获得**判定（兑换不会熄灭成就）；
- 部分商品限量（如飞仙石 3 件、星辰剑 2 件、原始真解 5 件），stock=0 表示不限量；
  兑换用条件 UPDATE（`stock=0 OR sold<stock`）兜住并发抢购；
- 未登录浏览公开；兑换 / 钱包 / 记录需登录。

### 后端
- schema.sql 第 11 节：`shop_item`（商品）+ `shop_order`（兑换记录=消耗账本）；data.sql 第 7 节 24 件种子；
- 实体 `ShopItem`（owned/remain/soldOut/affordable 为查询时补充字段）、`ShopOrder`；
  Mapper `ShopItemMapper`（countByCategory / increaseSold 条件更新）、`ShopOrderMapper`（sumSpent 等）；
- `ShopService(+Impl)`：search（关键词/分类/排序 default=热门优先+价格升/priceAsc/priceDesc，
  填充 owned、soldOut、affordable）、categories、wallet（earned/spent/available/orderCount）、
  redeem（事务：积分校验→库存校验→条件扣库存→写 order）、myOrders、spentPoints；
- `ShopController`：`/api/shop/list|categories|wallet|redeem|orders`；
- 积分口径联动：`ProfileServiceImpl`（totalPoints=可用，新增 earnedPoints/spentPoints，徽章按 earned）、
  `QuestController /quests/points`（新增 earned/spent）。

### 前端
- `views/Shop.vue`（新页）：宝库题头+搜索+热门宝物快捷、积分钱包卡（可用/累计/已消耗/次数）、
  品类+排序筛选、商品网格（品阶徽章/分类色/限量余量/已兑换件数/买不起置灰「积分不足」）、
  兑换确认弹层（所需积分/可用余额/兑换后余额/库存）、我的兑换记录时间线；
- `api/shop.js`；路由 `/shop`（登录守卫）；六页导航插入「商店兑换」（任务接取之后）；
- 我的主页：积分卡改「可用积分 · 累计 X / 已兑 Y」，名帖加「宝库已兑」chip + 「去宝库兑换」入口；
- style.css：新增 ≤1180px 导航再收窄规则（七项防挤压）。

### 已实测（2026-11-16）
- curl 全链路：categories（24 件四类）→ list 排序 → 兑换乾坤袋 -200（wallet 3900）→ orders/owned=1 →
  profile（total 3900/earned 4100/spent 200，徽章数不变）→ quests/points 同口径 →
  未登录 401 → 新号积分不足报「还差 110 积分」→ 临时限量商品二次兑换报「已被兑完」（条件更新兜并发验证通过）→
  测试数据与临时账号已清理；
- 无头 Chrome + CDP 真实点击：分类筛选 24→6、价格排序首卡「淬体丹 60」、卡片兑换→弹层→确认兑换
  （toast「兑换成功 · 花费 60 积分」、钱包 3900→3840、兑换记录 +1、卡片转「已兑换 1 件」）、
  七页导航回归全 PASS、1440/1024 无横向溢出、JS 异常 0（favicon 404 为项目历史遗留）；
- eslint 0 error、vite build 通过；后端已重新打包并在 8081 运行。

## 20. 删除游戏乐园 + 好友对战（2026-11-23）

> 本节取代第 19 节之后的导航描述：首页导航从八项减为七项
> 「功法首页 / 人物介绍 / 秘境首页 / 任务接取 / 商店兑换 / 修炼境界 / 我的主页 / 好友」
> （商店兑换之后不再有「游戏乐园」，好友页不再有对战）。

### 前端删除
- 删除 `src/views/Games.vue` 与 `src/components/games/`（ChineseChess.vue / Gomoku.vue 整目录）；
- 路由移除 /games（import、路由项、NEED_TOKEN）；八个页面 topnav 移除「游戏乐园」按钮与 goGames；
- Friends.vue 移除全部对战：⚔ 发起对战按钮、「发起对战」「战书与战况」右栏、竞技场 Teleport 弹层、
  对战 script 状态/轮询/函数，布局由三栏改两栏（fr-body 330px + 1fr，≤1200px 仍折叠）；
- `api/friend.js` 删除 7 个 battle* 接口函数。

### 后端删除
- FriendController 删 /battle/list|create|accept|decline|detail|move|finish 七个接口及 currentPoints
  （原仅为对战服务）；FriendService/Impl 删对战方法与 battleVO/myTurn/mustBeOpponent/parseMoves；
- 删除 `entity/FriendBattle.java`、`mapper/FriendBattleMapper.java`；
- QuestController /points 与 ShopServiceImpl.availablePoints 去掉 battleDelta，
  积分口径回归「任务+秘境累计发放 - 商店兑换消耗」；
- schema.sql 删 13.4 friend_battle 建表；老库已执行 `DROP TABLE IF EXISTS friend_battle`。

### 已实测（2026-11-23）
- 前端 eslint 0 error、vite build 通过（79 模块）；
- 后端 mvn package 成功并已在 8081 重启（旧进程占 jar 需先杀再打包）；
- curl 验证：/api/friends/battle/* 返回 code:404 接口不存在；/quests/points 返回
  points=earned-spent（admin 4600-840=3760，无 battleDelta 字段）；/friends/list 正常。

## 21. 好友论道改独立页面（2026-11-23）

- Friends.vue 删除中间「在左侧选择一位道友，开始论道」聊天面板与全部聊天状态/轮询；
  布局改双栏（左：寻访修士+收到申请，右：我的道友，max-width 980px）；
- 好友列表每行新增金色「论道」按钮 → 跳转 `/friends/chat?user=xxx`；
- 新增 `src/views/Chat.vue` 论道页：从好友列表解析对话对象（非好友/缺参自动回 /friends）、
  聊天盒 2.5 秒轮询、回车发送、自动滚底、输入框自动聚焦、「← 返回好友」按钮；
- 路由：`/friends/chat`（name=chat），已加入 NEED_TOKEN 守卫；
- 已实测：eslint 0 error、vite build 通过；vite dev 对 Chat.vue/Friends.vue transform 200。

## 22. 我的主页新增「我的背包」（2026-11-23）

- 后端：ProfileController 新增 GET /api/profile/backpack（需登录）；ProfileService(+Impl).myBackpack
  读 shop_order 按商品聚合（件数 count / 合计消耗 spent / 最近兑换 latestAt），
  联 shop_item 补卡面 glyph/品阶 grade/简介 desc（商品被后台删除时回退订单留档字段）；
- 前端：api/profile.js 新增 myBackpackApi；Profile.vue 页签由三个扩为四个
  「我的任务 / 我的秘境 / 修炼动态 / 我的背包」：列表展示 卡面图标+名称(×件数)+分类/品阶+最近兑换时间
  +共花积分，空态引导去宝库；
- 已实测：mvn package 重启 8081 后 curl admin /backpack 返回 九转还魂丹×3 / spent 840（与钱包口径一致）；
  未登录 401；eslint 0 error、vite build 通过；vite dev transform 200。

## 23. 无头浏览器实测 + 修复聊天记录查询 bug（2026-11-23）

### 🐛 修复：MP 嵌套 and().or().and() 吞掉 or()（FriendServiceImpl 两处）
- chatHistory / findRequest 原写法 `.and(k -> k.and(x->A).or().and(x->B))` 实测生成
  `WHERE ((A) AND (B))`——or() 被 MP 3.5.9 吞掉，双向条件 AND 连接恒为空，
  导致聊天记录永远查不到（发消息正常、历史为空）。
- 改为平铺写法：`.and(k -> k.eq(A).eq(B).or().eq(C).eq(D))`（AND 优先级高于 OR，语义正确）。
- 全项目 grep 确认无其他同类写法残留。以后新增双向 OR 查询务必用平铺写法并跑 SQL 日志验证。

### 无头 Chrome + CDP UI 冒烟测试（脚本 outputs/uitest-smoke.mjs，纯 Node22 原生 WebSocket）
- 测试数据：临时注册 uitest01 并与 admin 结为道友、对方发一条私信（测完已清理：
  chat_message/friend/friend_request/star_user 四表删除）；
- 13 项全部 PASS：主页四页签含背包 / 点开显示 九转还魂丹×3 共花840 / 好友列表有「论道」按钮 /
  旧聊天面板已移除 / 导航无游戏乐园 / 跳转 /friends?user=xx 论道页 / 名帖+历史消息渲染 /
  输入发送实时上屏；
- 后端已重新打包并在 8081 运行（含 bug 修复）；eslint/vite build 通过。

## 24. 新增「万宝拍卖行」（2026-11-23）

导航顺序：… 任务接取 / 商店兑换 / **拍卖行** / 修炼境界 …

### 玩法设计
- 拍品倒计时竞拍：起拍价 + 加价幅度，出价即**冻结积分**，被反超自动解冻退回；
- 截拍**懒结算**（任何列表/详情/出价请求先结掉到点拍品，无需定时任务）：
  最高价者得 → 冻结转实扣（写 shop_order，宝贝自动进「我的背包」）；
  无人出价流拍。后台可手动「截拍」提前落槌；
- 积分口径升级：**可用积分 = 任务/秘境累计发放 − 商店兑换消耗 − 竞拍冻结**；
  /shop/wallet 新增 frozen / bidding 字段，/quests/points 同步扣减 frozen。

### 后端
- 实体：AuctionLot（当前价/领先人/状态 ACTIVE-SETTLED-FAILED）、AuctionBid（ACTIVE/OUTBID/WON，即冻结账本）；
- AuctionLotMapper.raisePrice 条件更新兜并发（竞拍中+未截拍+价更高才生效）；
- AuctionService/Impl：listLots（状态/关键词/排序，含「即将截拍」=1h 内）、lotDetail、
  placeBid（校验最低价=当前价+幅度、冻结后可用、自己领先不可加价）、myBids、recentWins、frozenPoints；
- AuctionController /api/auction：list（公开）/ {id} / {id}/bid / mine / wins；
- AdminAuctionController /api/admin/auction：上新（durationMinutes 算 endAt）/ 截拍 / 删除（有出价不可删）；
- **shop_order.item_id 放开可空**（拍卖成交可不关联宝库商品，走名称留档进背包）——
  schema.sql 已改 + DataInitializer.migrateShopOrderItemIdNullable 对老库幂等 ALTER；
- DataInitializer.seedAuctionLots：auction_lot 空表时自动上架 6 件种子拍品（截拍时间 30min~5h 错开，
  itemId 关联宝库同名商品）。

### 前端
- 新增 src/views/Auction.vue：题头规则条 / 钱包（可用+冻结+竞拍中+拍得件数）/
  状态筛选（竞拍中、即将截拍、已成交、流拍）/ 拍品卡（实时倒计时 hot 脉冲、领先标记、我的冻结出价）/
  出价弹层（最低价提示、冻结说明）/ 我的竞拍 / 最近成交榜；5s 轮询 + 1s 倒计时；
- api/auction.js；路由 /auction（NEED_TOKEN）；9 个前台页面导航在「商店兑换」后新增「拍卖行」按钮；
- 后台新增 admin/AuctionManage.vue（上新表单 + 拍品表格 + 截拍/删除），菜单「拍卖专场」。

### 已实测（2026-11-23，测试数据已清理）
- eslint 0 error、vite build 通过；mvn package + 8081 重启成功；
- curl 全链路：出价 150 → frozen=150/available=3610；对方出 200 反超 → admin 解冻回 3760、
  对方 frozen=200；截拍 → SETTLED/winner/settlePrice=200，对方 spent=200/available=800，
  背包出现拍品（itemId 空，走留档兜底），mine 记录 WON；
- 坑①：Lombok 字段 iLead 的 JSON 序列化名是 **ilead**（getILead → ilead），前端要按 ilead 取；
- 坑②：shop_order.item_id 原为 NOT NULL，拍卖成交未关联商品时插入失败导致结算半途而废
  （lot/bid 已更新、order 未写入）→ 已放开可空并做老库迁移。

### UI 冒烟测试（2026-11-23 追加，脚本 outputs/uitest-auction.mjs）
- 无头 Chrome + CDP 实测拍卖行 **18 项断言全 PASS**：商店导航含「拍卖行」/ 跳转 /auction /
  题头规则条 / 钱包含冻结字段 / 7 张拍品卡 / 倒计时格式 / 出价弹层（最低价=起拍价、冻结提示）/
  确认出价 200 / 积分扣到 3560 / 卡片「我在领先（200）」/ 我的竞拍「冻结中」；
- 🐛 测试揪出漏网之鱼：Shop.vue 自身导航「商店兑换」是 active 写法，当初批量 sed 模式没匹配到、
  文件列表也漏了它 → 商店页没有「拍卖行」入口。已补（active 按钮行 + goAuction）。
  ⚠ 以后批量改导航：active 态页面的按钮写法不同，必须单独核对每个页面的 nav 块。
- 测试数据（UI冒烟灵石拍品/出价/admin 消耗记录）已清理，库里剩 6 件种子拍品。

### 懒结算自动到点实测（2026-11-23 追加）
- 造两个 1 分钟专场：A 有人出价 150 / B 无人出价；到期后仅访问 /auction/list 即自动结算——
  A → SETTLED winner=admin settlePrice=150（冻结 150 → shop_order 实扣 spent 990、背包+1），
  B → FAILED 流拍；admin 钱包 frozen 归零、available 全程 3610 不变，mine 记录 WON。测试数据已清理。
- 坑：curl 查询串里的中文必须 URL 编码（--data-urlencode），裸中文会导致请求直接失败。
- 全站 15 个关键接口回归 HTTP 200；对战接口业务码仍 404（已删）。

## 25. 战力体系 + 物品效果与使用（2026-11-25 新增）

### 玩法设计
- **总战力 = 境界基础战力 + 装备武器战力 + 丹药限时增益**：
  基础战力 = (境界序号+1)×100（搬血 100 … 仙帝 1800，与「修炼境界」修为体系联动）；
- **武器**（装备型，不消耗）：按品阶给战力 绝世600 / 绝顶360 / 一流180 / 上乘90 / 中乘40；
  使用=装备（每账号一件，换装自动卸旧），再点同武器=卸下；
- **丹药**（消耗型，服一枚少一枚）：六枚种子各不同——
  淬体丹 战力+60/30min、万灵血丹 +120/60min、九转还魂丹 +260/120min、涅槃丹 +500/180min（限时增益可叠加）；
  神曦丹 修为+150、悟道丹 修为+300（即时入账 user_cultivation，写 cultivation_log type=PILL）；
- 法宝 / 高级功法暂无使用效果（接口友好报错）；后台新加的未知丹药按品阶兜底（战力+品阶收益/30min）。

### 后端
- `common/ItemEffects`：效果规则唯一事实源（武器按品阶、丹药按名称，Effect(type,value,minutes,label)）；
- 实体 `UserEquip`（user_equip 装备位，username 唯一）+ `ItemUseLog`（item_use_log，丹药消耗账本，
  剩余=shop_order 件数−已使用件数；POWER 型带 expires_at）；
- schema.sql 第 15 节两张新表（CREATE IF NOT EXISTS，启动幂等，老库免迁移）；
- ShopItem 非表字段 effectType/effectValue/effectMinutes/effectLabel，ShopServiceImpl.search 时经 ItemEffects 填充；
- ProfileService(+Impl)：`power(username)`（total/base/weaponPower/buffPower/weapon/buffs）+
  `useItem(username,itemId)`（武器装备切换 / 丹药消耗生效，@Transactional）；ProfileVO 新增 combatPower + power；
- ProfileController：GET `/api/profile/power`、POST `/api/profile/backpack/use`（body {"itemId":N}）；
  summary 内嵌 power 详情（名帖/统计条直显）。

### 前端
- Profile.vue：名帖 chips + 统计条新增「⚔ 总战力」卡（悬浮显示构成）；背包页签每行显示效果文案 +
  丹药剩余枚数 + 「装备/卸下/服用」按钮（使用后本地同步战力，丹药刷新背包、武器本地切换）；
- Shop.vue：商品卡与兑换弹层新增效果徽章（战力橙 / 修为翠）；api/profile.js 新增 powerApi/useItemApi。

### 已实测（2026-11-25）
- mvn package 重启 8081（旧进程占 jar 需先杀）；curl 全链路：
  shop/list 六武器六丹药 effectLabel 全部正确 → 兑换星辰剑 480 → 装备 +600（700→1300）→
  服九转还魂丹 +260（buff 119min）→ 再服一枚叠加 520（total 1820）→ 卸下 -600 →
  神曦丹 修为+150 入账（overview exp+150，logs 出现 PILL「丹药助力」）→
  背包 remaining 3→1→0 正确 → 法宝使用 400「暂无可生效的效果」→ 未登录 401；
- eslint 0 error（修掉 powerApi 未使用 warning）、vite build 通过；后端已打包并在 8081 运行。
- UI 冒烟（无头 Chrome+CDP，脚本 swallowed-star-vue/uitest-power.mjs，测试前走 API 复位状态）：
  22 项全 PASS——登录 → 名帖/统计条战力徽章与构成明细 → 背包使用按钮/剩余枚数/效果文案 →
  服用丹药 toast+战力实时+260+余 1→0+按钮禁用 → 装备星辰剑 +600+「装备中」标记 →
  商店 12 枚效果徽章+弹层「物品效果」行 → 1440px 无横向溢出；
- 坑：uitest 脚本里 Node 层正则别写 \\s（会匹配字面量反斜杠），evalJs 模板串里才需要双反斜杠；
- admin 现状：星辰剑装备中、九转还魂丹/神曦丹已服完（演示态，重兑即可再测）。

## 26. 大荒斗法 · 对战页（2026-11-25 新增）

导航增至十项：… 好友 / **大荒斗法** / 我的主页（斗法在「我的主页」之前）。

### 玩法设计
- **回合制 PvE**，玩家属性全部来自真实账号：攻击=总战力（境界+武器+丹药实时联动）、
  血量=1000+总战力×2；技能=普通攻击（保底无冷却）+ 装备武器专属杀技（1.8×/冷却3）+
  **已参悟功法化技能**（品阶定倍率：绝世2.4/绝顶2.0/一流1.6/上乘1.3/中乘1.0，冷却2-4回合，最多取六部）；
- **丹药战斗中可用且真实消耗**（复用背包 item_use_log 账本）：战力丹→攻击即时提升；修为丹→药力护体回血(数值×2)，均不耗回合；
- 增强机制：暴击15%×1.8、敌方闪避8%、连击20%追击×0.6、敌方残血(<30%)狂暴+30%攻、我方闪避8%；
- 对手 4 档（common/BattleArena 纯代码配置）：妖狼王(上古3000/320/奖80) → 噬金蜈蚣(真仙6500/560/150)
  → 妖皇分身(仙王11000/880/260) → 不死天皇残影(仙帝18000/1300/450)；
- 得胜奖励修为（CultivationLog type=BATTLE「斗法得胜」入账问道台），战斗留痕 battle_log(WIN/LOSE/FLEE)，连胜计数；
- 高战力号对低档对手会秒杀——属数值预期，低档是给新号试刀的。

### 后端（全部 /api/battle/*，需登录）
- `service/BattleService(+Impl)`：**内存会话制**（ConcurrentHashMap，每账号一场，10 分钟不活动自动废弃），
  会话含双方血量/回合/冷却 map/日志/狂暴标记；skill() 返回 events[] 事件流（actor/type/damage/text）供前端逐条播动画；
- `common/BattleArena`（对手配置）、`entity/BattleLog`+Mapper（statsByUser 统计）、
  schema.sql 第 16 节 battle_log（CREATE IF NOT EXISTS，老库免迁移）；
- 接口：GET `/lobby`（对手图鉴+我的面板+战绩）、POST `/start|/skill|/pill|/flee`、GET `/state`（断线重连）、`/logs`；
- ⚠ 坑：技能 map 里 cd 是 Integer，取值强转 Double 会 CCE（首测踩过，已修）。

### 前端
- `views/Battle.vue`（新页）：大厅（我的战力面板+4 档对手卡+战绩列表）与竞技场两阶段；
  竞技场：双方血条卡对峙+VS、技能按钮（品阶配色/冷却遮罩）、丹药行、战况实录、结算弹层（得胜/落败/撤退）；
- **攻击动画**：扑击位移（我左冲/敌右冲）、功法=飞行法球+命中爆闪、武器/普攻=金色斩击线、
  命中=抖动+红闪、治疗=翠光、伤害/治疗/闪避/狂暴飘字，事件流逐条播放（busy 锁防连点）；
- `api/battle.js`；路由 /battle（NEED_TOKEN）；**10 个前台页导航在「我的主页」前插入「大荒斗法」**
  （常规页/active 态页/Home 数组式三种写法分别处理，吸取第 24 节教训）。

### 已实测（2026-11-25）
- mvn package 重启 8081；后端接口级 14 项 PASS（battle_test.py）：开战/重复开战守卫/功法技/武器技冷却推进与拦截/
  丹药真实消耗攻击实时+60/WIN 修为入账(overview totalExp 增长)/逃跑/战绩统计/401/参数错误；
- 无头 Chrome UI 冒烟（uitest-battle.mjs）**22 项全 PASS**：导航(含 active 页抽查)/大厅 4 对手/开战进竞技场/
  8 技能渲染/普攻敌血下降/回合推进/结算弹层「斗法得胜·修为+80」/再战回大厅/1440px 无溢出
  （首跑 1 条 FAIL 为敌方 8% 闪避随机事件，重跑全绿）；
- eslint 0 error、vite build 通过；⚠ 再踩 Node 层正则双反斜杠坑（第 25 节已记，写脚本时先想起来）。
- 边界补测（battle_test_edge.py）：新号（搬血 base100/攻100/血1200）仅普攻 1 技正确，
  6 回合被狼王咬死走 LOSE 路径；神曦丹战斗回血 +300（EXP 型 ×2）正确；
  导航增至 10 项后 12 档宽度（1920→600）scrollWidth 全部无溢出（≤760 隐藏菜单兜底）；
  临时账号 uitest02 已通过 /api/admin/users/{id} 删除，库内无测试残留。

## 27. 任务接取/秘境首页：卡面图标删除 + 秘境封面图（2026-12-02）
- 删除 glyph 卡面图标（仅前台展示，后端字段/数据/后台表单均未动，可随时恢复）：
  - Quests.vue / Realms.vue：任务卡与秘境卡的 `.glyph` div、详情弹层 `.glyph big`、
    `glyphStyle()` 函数、`.glyph` CSS 全部移除；两页新增 `coverSrc(item)` 回退逻辑
    `item.cover || '/quest/${id}.jpg'`（任务）/`item.cover || '/realm/${id}.jpg'`（秘境）。
- 秘境厚涂概念图封面：AI 生成 8 张（虚神界/神灵之墓/十凶陨落之地/至尊殿堂遗迹/
  仙古战场/太阳神殿/古矿洞/大荒祖地），Pillow 等比缩放+居中裁切至 1024×683、JPG 82，
  按 DB id 映射存 `swallowed-star-vue/public/realm/{1..8}.jpg`（与 quest/gongfa 封面同规格，
  保留右下角 AI 生成水印）。转换脚本 `C:/Users/Administrator/WorkBuddy/2026-12-02-09-30-33/.workbuddy/tmp/realm_covers.py`。
- 前端 Realms.vue 新增 `.realm-cover`/`.detail-cover`（卡片封面 + 详情弹层封面，16:9，
  cover-failed 时隐藏，hover 放大），与 Quests.vue 同款。
- 已实测：eslint 0 error、vite build 通过；无头 Chrome(CDP) 11 项全 PASS——
  8 卡渲染、glyph=0、8 张封面加载成功且路径 `/realm/{id}.jpg`、详情弹层封面正常、
  1500px 无横向溢出、JS 异常 0；截图 outputs/秘境首页-封面列表.png、秘境首页-厚涂封面.png。
- 坑：CDP 自动化登录别模拟 UI 填报（v-model 事件不稳），直接 fetch 登录接口拿 token
  写 localStorage 的 `ss_token`/`ss_session` 更可靠；脚本 uitest-realm-cover.mjs。

## 28. 商店兑换 · 24 件宝物图（2026-12-04）
- 为商店 24 件商品（丹药/法宝/武器/高级功法各 6 件）AI 生成国漫3D厚涂风宝物图，
  风格与人物头像/秘境封面一致（单品居中、深色魔幻背景、电影级光效）；
- 原图（1024²）存 `C:/WorkBuddyTmp/shop_raw/{1..24}.png`；Pillow 处理脚本
  `C:/WorkBuddyTmp/shop_process.py`：裁底部水印 9% → 居中裁方 → 640² JPG q82 progressive，
  按 DB id 存 `swallowed-star-vue/public/shop/{1..24}.jpg`（55-111KB/张）；
- Shop.vue 新增 `coverSrc(item)`（`item.cover` 优先，回退 `/shop/${id}.jpg`），
  卡片与兑换弹层加 `.shop-cover`/`.detail-cover`（16:9，`@error` 挂 cover-failed 隐藏），
  保留 emoji glyph 作卡面小图标，后端字段/DB 均未动；
- 已实测：eslint 0 error、vite build 通过（88 模块）；无头 Chrome+CDP 脚本
  `uitest-shop-cover.mjs` 10 项全 PASS——24 卡/24 图全加载、路径 `/shop/{id}.jpg`、
  详情弹层封面正常、1500px 无横向溢出、JS 异常 0；
  截图 outputs/商店兑换-宝物图{列表,卡片,详情弹层}.png。
- 坑：`loading="lazy"` 的图在 CDP 断言时必须先逐屏滚动触发加载，否则视口外图片
  `naturalWidth=0` 被误判为加载失败（首跑 12/24，滚动后 24/24）。

## 29. 拍卖行 · 6 件拍品图（2026-12-04）
- 为拍卖行 6 件拍品（九转还魂丹/聚灵阵盘/乾坤袋/妖皇尺/星辰剑/鲲鹏宝术残卷）AI 生成
  国漫3D厚涂风拍品图，区别于商店图：每件置于黑曜石展台 + 聚光灯 + 拍卖厅鎏金背景；
- 原图（1024²）`C:/WorkBuddyTmp/auction_raw/{1..6}.png`；处理脚本
  `C:/WorkBuddyTmp/auction_process.py`（同上裁水印 9%→裁方→640² JPG q82），
  按 auction_lot.id 存 `swallowed-star-vue/public/auction/{1..6}.jpg`（70-106KB/张）；
- Auction.vue 新增 `coverSrc(lot)`（`lot.cover` 优先，回退 `/auction/${lot.id}.jpg`），
  拍品卡 + 出价弹层 + 成交详情弹层三处加 `.au-cover`/`.detail-cover`（16:9），
  emoji glyph 保留；后端/DB 未动；
- 已实测：eslint 0 error、vite build 通过（88 模块，`--outDir dist_verify` 绕开沙箱
  对旧 dist 55 文件的批量删除守卫）；CDP 脚本 `uitest-auction-cover.mjs` 10 项全 PASS——
  6 卡/6 图全加载、路径 `/auction/{id}.jpg`、出价弹层封面正常、1500px 无横向溢出、JS 异常 0；
  截图 outputs/拍卖行-拍品图{列表,出价弹层拍品图}.png。

## 30. 商店/拍卖行删除卡面图标 glyph（2026-12-04）
- 沿用第 27 节做法：仅前台展示移除，后端字段/数据/后台表单均未动，可随时恢复；
- Shop.vue / Auction.vue：删除卡片 `.glyph` div、详情弹层 `.glyph big`、
  `glyphStyle()` 函数、`.glyph` CSS；因封面图已就位，图标冗余；
- 保留记录列表小图标：Shop 兑换记录 `.o-icon`（CAT_ICONS 分类图）、
  Auction 最近成交 `.w-glyph` / `.o-icon`——这些是列表行图标非卡面，不受影响；
- 已实测：eslint 0 error、vite build 通过（88 模块）；CDP 脚本
  `uitest-glyph-removed.mjs` 9 项全 PASS——两页卡/弹层 glyph=0、封面图 24+6 全加载、
  1500px 无横向溢出；截图 outputs/商店兑换-无卡面图标.png、拍卖行-无卡面图标.png。

## 31. 四页补图 · 斗法对手立绘 + 功法/丹药/秘境图复用（2026-12-04）
- 补齐审查发现「修炼/斗法/好友/我的主页 4 页 0 图」问题；核心是斗法 4 对手立绘，
  其余三页全复用现有图（零新生成）：
  - Battle.vue：AI 生成 4 张国漫3D厚涂风对手立绘（妖狼王 wolf / 噬金蜈蚣 centipede /
    妖皇分身 yao / 不死天皇残影 emperor），原图 C:/WorkBuddyTmp/battle_raw，
    处理脚本 battle_process.py（裁水印9%→裁方→720² JPG），存 public/battle/{id}.jpg（118-155KB）；
    大厅对手卡 `.opp-portrait`（4/3 出血、emoji 回退）+ 竞技场 `.foe-avatar` 圆形头像均加立绘，
    `oppCover(o)` 回退 `/battle/${o.id}.jpg`（state/lobby 返回 opp.id 为 wolf/centipede/yao/emperor）；
  - Cultivation.vue：典籍卡 `.glyph`→`.gf-cover`，`gongfaCover(g)` 复用 `/gongfa/${g.id}.jpg`（29 张）；
  - Profile.vue：背包 `itemCover(itemId)`→`/shop/{id}.jpg`、任务 `questCover`→`/quest/{id}.jpg`、
    秘境 `realmCover`→`/realm/{id}.jpg`，统一 `.line-cover` 类 + emoji 回退；
    修炼动态 Activity 无 id 字段，保留 emoji；
  - Friends.vue：star_user 无 avatar 字段，用 username 确定性 hash 映射 22 张 avatars 作道友头像，
    `userAvatar(name)` + `selfAvatar`，搜索/申请/好友列表/导航自己四处头像均加图，首字母回退。
- 已实测：eslint 0 error、vite build 通过（88 模块）；CDP 脚本 `uitest-portraits.mjs`
  19 项全 PASS——4 对手立绘、竞技场敌头像、29 典籍封面、好友头像、背包/任务/秘境图全加载，
  路径正确、1500px 无横向溢出；截图 outputs/斗法-对手立绘{大厅,竞技场敌方立绘}.png、
  修炼境界-典籍封面.png、好友-道友头像.png、我的主页-背包任务秘境图.png。
- 坑①：`.opp-glyph` 的 filter 创建层叠上下文会盖住无 z-index 的 img → img 加 `z-index:2`、
  `::after` 遮罩加 `z-index:3`；
- 坑②：Battle 内存会话 10 分钟不活动才废弃，CDP 连测需先 flee 清残留会话，
  否则二次进 /battle 直接显示竞技场、opponents=0；
- 坑③：好友页验证需临时造第二个账号结成好友（库里原只有 admin 1 人），测后删除账号
  （DELETE /api/admin/users/{id}）+ 清 friend/friend_request 表（字段 owner/friend、from_user/to_user）。
- 坑④：Battle 内存会话 10 分钟不活动才废弃的补充——CDP 脚本末尾也会开战，务必下次进来先 flee；
  另外 bash 跑多页面脚本默认 120s 超时会 SIGTERM，需显式加大 timeout。

## 32. 工程规范修复（2026-12-04，审查遗留项）
- 接第「项目缺漏审查」的遗留项，批量修复（不改任何业务逻辑）：
  - `vite.config.js`：代理从写死 `192.168.68.71:8081` 改为 `loadEnv` 读 `VITE_API_TARGET`，
    默认 `http://localhost:8081`；跨机器场景在项目根建 `.env.local` 写 `VITE_API_TARGET=http://ip:8081`。
    已实测改后 dev server 自动重启、代理登录仍 code=0 拿到 token。
  - 新增根目录 `.gitignore`：忽略 node_modules/target/dist*/outputs 截图/日志/IDE/
    `.env.local`/Vite 配置临时文件；生效后 git status 不再显示 dist_verify 等临时目录。
  - `index.html`：加 `<link rel="icon" href="/favicon.svg">` + theme-color；
    新建 `public/favicon.svg`（金色符文环 + 「荒」字），实测 200。
  - 前端 `README.md`：从「吞噬星空」旧版整体重写为当前《完美世界》项目（真实 13 前台页 +
    9 后台页路由表、代理环境变量说明、public 图片目录清单）。
  - 后端 `application.properties`：29 个 `?` 乱码注释重写为中文；顺带修复原
    `logging.pattern.file=logging.pattern.console=...` 的重复前缀 bug（现在是正确的格式串）。
  - `application-prob.properties` → `application-prod.properties`（拼写错误，全项目无引用）。
  - eslint 2 条历史 warning 清零：Starfield.vue 删未用的 `rndInt`/`rnd`、Quests.vue `catch(e)`→`catch`。
- 已实测：eslint 全项目 0 error 0 warning；vite build 通过（88 模块）；
  代理登录 code=0；favicon 200；乱码 0。
- 坑：Vite 每次改配置会生成 `vite.config.js.timestamp-*.mjs` 临时文件，已加入 .gitignore 并清理。

## 33. 每日签到 + 日常任务（2026-12-11 新增）

导航增至 **11 项**，在「大荒斗法」与「我的主页」之间插入「每日签到」→ `/daily`（`ss_token` 守卫）。
定位：签到发积分、日常任务引导玩遍各模块（参悟/吐纳/悬赏/秘境/宝库/斗法/论道/竞拍）。

### 规则
- **签到**：每账号每日一次；连续签到积分递增 `10 + (n-1)*5`，单日上限 60；
  每满 7 天额外 +30（里程碑）。断签（最近一次不是昨天）连续天数归 1。
- **日常任务**：8 项 `common/DailyQuests.TASKS`（comprehend 15 / meditate 10 / quest 15 /
  realm 15 / shop 10 / battle 20 / chat 10 / auction 15）。**服务端按行为表当日记录自动判定完成**
  （gongfa_comprehend / cultivation_log(MEDITATE) / quest_accept / realm_signup / shop_order /
  battle_log / chat_message(sender) / auction_bid），完成后本人点「领取」发积分，每任务每日一次。
- **积分口径升级**：签到 + 任务奖励计入 `earned`（与任务/秘境发放同源），
  可用积分 = earned(任务+秘境+签到+任务奖励) − 商店消耗 − 竞拍冻结。

### 数据结构（schema.sql 第 17 节，CREATE IF NOT EXISTS，老库免迁移）
- `daily_checkin`：username + checkin_date(uk) + streak + points，签到积分账本；
- `daily_task_log`：username + task_code + task_date(uk) + points，任务领取账本。

### 后端
- `common/DailyQuests`（签到/任务规则唯一事实源：BASE 10 / STEP 5 / CAP 60 / STREAK7_BONUS 30，8 项任务定义含 code/name/desc/icon/route/points/checkKind）；
- `entity/DailyCheckin|DailyTaskLog` + `mapper/DailyCheckinMapper|DailyTaskLogMapper`（各含 sumPoints）；
- `service/DailyService(+Impl)`：overview（签到状态/连续天数/今日积分/七日里程碑 + 任务列表 done/claimable/claimed + 汇总）、
  checkin（防重复、连续天数、7 天奖励，@Transactional）、claim（校验今日已完成 + 防重复领取）、earnedBonus；
  行为完成判定走 JdbcTemplate 参数化 SQL（不改动业务 mapper）；
- `controller/DailyController`：GET `/api/daily/overview`、POST `/api/daily/checkin`、POST `/api/daily/claim` {code}，
  全部需登录（TokenStore 判空）；
- **积分接入 4 处**：QuestController.points（新增 dailyPoints 字段）、ProfileServiceImpl.summary、
  ShopServiceImpl.wallet/redeem/availablePoints、AuctionServiceImpl.placeBid（此处只注入两个新 Mapper，避免循环依赖）。

### 前端
- `api/daily.js`（overview/checkin/claim）；`views/Daily.vue`（金色玄幻风：签到卡连续天数大字+七日进度格+签到按钮、
  今日奖励/七七之期标记、8 张任务卡（图标/积分/状态胶囊/「去完成」跳转/「领取」）、进度条、底部积分账本）；
- 路由 `/daily`（NEED_TOKEN）；**11 个前台页面导航全部插入「每日签到」**（普通页/active 态页/Home 数组式三种写法分别处理）。

### 已实测（2026-12-11）
- 后端 mvn clean package（旧 java 进程占 jar 需先 Stop-Process 再打包）重启 8081；curl 全链路 PASS：
  签到 +10 → 重复签到拒绝 → 未完成领取拒绝 → 吐纳后 done/claimable 正确 → 领取 +10 → 重复领取拒绝；
  造 6 天历史签到 → 今日第七天 streak=7 +40 +30 里程碑=70 正确；断签重置 streak 0→1；
  三处积分口径一致（quests/points、shop/wallet、profile/summary 的 earned 同步增长，dailyPoints 正确）；未登录 401；无效任务码拒绝；
- 前端 eslint 0 error、vite build 通过（91 模块）；无头 Chrome+CDP 脚本 `uitest-daily.mjs` **13 项全 PASS**——
  导航 11 项且高亮、签到卡/8 任务卡/七日格/账本渲染、1500px 无横向溢出、点击签到变「今日已签」且积分 3760→3770、
  「去完成」跳转 /cultivation、JS 异常 0；截图 outputs/每日签到-{页面,已签}.png；
- **11 页导航回归**（脚本 `uitest-daily-nav.mjs`）**45 项全 PASS**：11 个前台页逐页核对——导航均为 11 项、
  均含「每日签到」入口、active 高亮逐页准确（含 Battle/Profile 的 active 态写法）、
  1500/1366/1200/1024 四档宽度零横向溢出、全站 JS 异常 0（证实批量注入未踩 active 态坑）；
- 测试数据（admin 签到/任务/吐纳记录）已全部清理，库内无残留（积分回到 earned 4600 / 可用 3760）。

## 34. 全服排行榜（2026-12-11 新增）

导航增至 **12 项**，在「人物介绍」后插入「全服排行榜」→ `/leaderboard`（`ss_token` 守卫）。
定位：把已有的战力 / 积分 / 境界 / 战绩数据聚合成四个榜，另附人物志天骄榜，一览全服高低。

### 四个榜与口径（全部复用既有数据，未新增业务表）
- **战力榜**：境界基础 `(realm_index+1)×100` + 装备武器（`ItemEffects.weaponPower(grade)`）+ 生效丹药增益，
  与 `/api/profile/power` 的 `total` 严格同源；
- **积分榜**：按**历史累计获得**排名（`quest_accept` + `realm_signup` 的 COMPLETED + `daily_checkin` + `daily_task_log`），
  兑换消耗不减名次；行内另示「可用 = 累计 − `shop_order` 消耗」；
- **境界榜**：`realm_index` 降序 → `total_exp` 降序 → `breakthrough_count` 降序；
- **天骄榜（双栏）**：上为玩家综合榜，下为人物志 NPC 实力榜（`world_character.rank_score`，与人物志页右侧天骄榜同源）。
  天骄分 = 战力×1 + 累计积分×1 + 境界×300 + 任务完成×80 + 秘境通关×120 + 斗法胜场×60；
  段位 盖世天骄(≥12000) / 绝世天骄(≥8000) / 一方天骄(≥5000) / 后起之秀(≥2500) / 初露锋芒。

### 后端
- `common/LeaderboardRules`（天骄权重、段位、limit 收敛的唯一事实源，含 scoreBreakdown 供前端展示「凭什么排名」）；
- `mapper/LeaderboardMapper`：用户 / 修炼档案 / 累计积分（四源 UNION）/ 消耗 / 任务完成 / 秘境通关 / 斗法胜场 /
  装备武器 / 生效丹药 / 人物志榜，全部聚合 SQL，一次取回（不逐用户查库）；
- `service/LeaderboardService(+Impl)`：组装四榜 + 每榜名次（在**完整**榜单计算，不受 limit 截断）+ 全站统计 + 我的名次；
- `controller/LeaderboardController`：`GET /api/leaderboard/overview?limit=50`（默认 50，上限 100），需登录（TokenStore 判空）；
- `common/ItemEffects#weaponPower(grade)` 抽出复用（`of()` 同步改为调用它，口径单点）。

### 演示修士（幂等种子）
- `DataInitializer.seedDemoRankPlayers()`：首次启动灌入 12 位修士（`yejingchen` 叶惊尘 / `luoqingshuang` 洛青霜 /
  `chutiankuo` 楚天阔 … 密码同 `123456`），已存在则跳过；
- **积分不是写死字段**：全部由真实账本产生（`quest_accept` 已完成、`realm_signup` 已通关、`shop_order` 武器消耗），
  与个人主页 / 钱包口径完全一致，删记录即回退；配套 `user_cultivation` 境界、`user_equip` 装备、`battle_log` 胜场。

### 前端
- `api/leaderboard.js`（overview）；`views/Leaderboard.vue`：
  题头（暗晕底衬保证亮背景可读）+ 全站概览 4 卡 + 四页签（带我的名次胶囊）+ 我的名次卡（四维名次+天骄分解）+
  榜单行（魁/亚/季徽章、段位胶囊、口径副行、金色实力条、我的行翠色高亮）+ 天骄页签下人物志 NPC 卡片栏 + 口径说明；
- 路由 `/leaderboard`（NEED_TOKEN）；**12 个前台页面导航全部插入**（普通页 / Characters 的 active 态 / Home 数组式分别处理）。

### 顺带修掉的两个全局问题
- `--grad-start` 从未定义 → 签到页与排行榜题头的渐变字 `background-clip:text` 失效、标题**完全不可见**；
  已在 `style.css :root` 补 `--grad-start:#fff8e2`（签到页一并恢复）；
- 导航增至 12 项后 1500/1366/1280 下按钮被压缩**折成 2~3 行**；已在 style.css 用
  `.topnav .nav-menu .nav-item{white-space:nowrap;flex:0 0 auto}`（更高优先级压过各页 scoped 规则）+ 1560/1440/1280/1160/1040 五档渐进收窄，1040 以下菜单横向滚动兜底。

### 已实测（2026-12-11）
- 后端 `/api/leaderboard/overview` **34 项全 PASS**：四榜条数 13、四榜排序正确、名次连续 1..13、
  我的战力=profile/power.total、我的累计积分=wallet.earned=profile.earnedPoints、我的可用=wallet.available、
  叶惊尘战力 2300（1700 基础+600 星辰剑）/ 累计积分 7000（任务 4800+秘境 2200）/ 消耗 480 / 天骄 16260 分、
  天骄公式逐项吻合、人物志 20 位按实力降序、未登录 401、limit=3 / 999→100 / -5→50 收敛正确；
- 前端 eslint 0 error、vite build 通过（94 模块）；CDP `uitest-leaderboard.mjs` **30 项全 PASS**：
  导航 12 项且高亮、四页签渲染、概览 4 卡、我的名次 4 项、战力榜 13 行、魁/亚/季徽章、榜首 2,300、
  我的行高亮、切积分榜（单位=累计积分 / 榜首 7,000 / 行内可用）、切境界榜（第 17 境 / 准仙帝）、
  切天骄榜（13 个段位胶囊、首位盖世天骄、人物志 20 卡、首位石昊、4 条口径说明）、
  1500/1366/1200/1024 零横向溢出、760 窄屏折叠、导航跳转 /daily、JS 异常 0；
  截图 `outputs/排行榜-{战力榜,积分榜,境界榜,天骄榜,人物志天骄,窄屏}.png`；
- 13 个前台页面导航回归（`uitest-lb-nav.mjs`）**66 项全 PASS**：每页 12 项、含入口、active 准确、导航单行、1500/1200 零溢出、JS 异常 0。

## 35. 我的主页更换头像 + 后台头像管理（2026-12-11 新增）

### 用户侧
- 我的主页大头像和顶部导航头像均显示用户自定义图片；点击大头像或「更换头像」选择图片。
- 支持 JPG / PNG / WebP，原图上限 10MB；浏览器用 canvas 居中裁剪并压缩为 256×256 JPEG data URI 后上传。
- 名帖信息行新增「恢复默认」，清除后回退昵称首字头像；上传中按钮禁用，成功/失败有 toast。
- 头像与账号绑定，刷新、退出重新登录后仍保留。

### 后端
- `star_user` 新增 `avatar MEDIUMTEXT`，`schema.sql` 启动自动补列（老库幂等迁移）。
- `common/AvatarRules`：唯一头像校验规则，仅允许 JPG/PNG/WebP data URI，解码后 ≤1MB，
  校验 Base64 和文件魔数，拒绝伪造后缀、外链 URL、空内容。
- `PUT /api/profile/avatar` {avatar} 上传/更换（null 恢复默认）、`DELETE /api/profile/avatar` 恢复默认；
  `GET /api/profile/summary` 返回 avatar；未登录 401。
- **关键坑**：MyBatis-Plus 默认 NOT_NULL 策略会忽略 set(null)，清头像必须用
  `Wrappers.<User>lambdaUpdate().eq(User::getId,id).set(User::getAvatar,null)`，不能 updateById(null)。

### 后台联动
- `GET /api/admin/users/list` 的 AdminUserVO 返回 avatar；用户管理新增头像缩略图列，
  无图时显示昵称首字；操作列新增「清除头像」，二次确认后调 `DELETE /api/admin/users/{id}/avatar`。
- 清除接口需管理员 Bearer token（普通用户 403），支持清除管理员自己的头像以便处理违规图片。

### 已实测
- 后端 mvn package 通过并重启 8081；接口脚本 `test_avatar_api.py` **14/14 PASS**：
  未登录 401、伪造 PNG 拒绝、外链拒绝、PNG 上传、summary 返回、重新登录保留、
  后台列表返回、普通用户清头像 403、管理员清除、清除后 null、用户恢复默认、临时账号清理。
- 前端 eslint 0 error、vite build 通过（95 模块）；CDP `uitest-avatar.mjs` **14/14 PASS**：
  真实文件选择上传、主页/导航头像同步、恢复默认按钮、后端保存、刷新保留、1500px 无溢出、
  后台缩略图、二次确认清除、用户端同步默认；截图 `outputs/我的主页-更换头像.png`、
  `outputs/后台管理-修士头像.png`。
- 所有临时测试账号已删除，无测试头像残留；用户原有头像未被改动。

## 36. 头像全站同步（2026-12-11）

### 统一组件与会话
- 新增 `components/UserAvatar.vue`：真实 avatar → 昵称首字回退，图片加载失败自动回退；
  导航、主页、好友、聊天、排行榜、斗法、后台统一使用，避免各页策略不一致。
- `useAuth.js` 登录与 `/auth/me` 均缓存 avatar；主页更换/恢复头像后调用 `updateSessionAvatar`
  同步本地会话，导航不会继续显示旧图。
- Friends 原先按 username 哈希选 `/avatars/*.jpg` 的逻辑已移除，未设置头像时统一显示昵称首字。

### 接口透传
- `LoginResponse` 新增 avatar，`/api/auth/login|me` 返回真实头像。
- 好友搜索、好友列表新增 avatar；好友申请新增 userAvatar。
- `LeaderboardMapper.allUsers` 查询 avatar，榜单 Row/toMap 透传（含 me 与四个榜）。
- `BattleServiceImpl.playerPanel` 不再返回昵称首字，改返回真实 avatar；大厅与战斗面板同源。
- `/api/admin/me` 返回 avatar，后台登录会话与顶栏同步；后台登录响应也缓存 avatar。

### 页面覆盖
- 13 个前台页面导航：首页、人物、排行榜、秘境、任务、商店、拍卖、修炼、好友、斗法、签到、主页、聊天。
- 好友搜索 / 收到的申请 / 好友列表 / 聊天对象 / 排行榜我的名次与榜单行 / 斗法大厅与战斗我方 /
  我的主页 / 后台顶栏 / 后台修士账号列表。
- NPC 人物志头像、斗法敌方立绘属于固定内容，不随用户头像变化。

### 已实测
- 接口 `test_avatar_sync.py` **15/15 PASS**：login/me、头像上传、好友申请 userAvatar、
  好友列表/搜索 avatar、排行榜行、斗法大厅/战斗、后台管理员信息；临时账号及好友关系已清理。
- CDP `uitest-avatar-sync.mjs` **22/22 PASS**：13 页导航真实头像、好友列表/搜索、聊天对象、
  排行榜图片加载、斗法大厅/战斗、后台用户头像；截图 `outputs/全站头像-{好友,聊天,排行榜,斗法}.png`。
- 前端 eslint **0 error / 0 warning**、vite build 通过（97 模块）；后端 package 通过并重启 8081。
