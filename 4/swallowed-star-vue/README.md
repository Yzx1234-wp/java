# 完美世界 · 大荒仙路（Vue 3 + Vite）

《完美世界》玄幻主题的全栈修仙 Demo 前端，对接 `springBootTest` 后端（Spring Boot + MySQL）。
仙古金 + 翠柳青配色，大荒背景图，AI 生成的国漫风人物头像与宝物封面。

> 完整的模块说明、数据结构与开发记录见项目根目录 [`PROJECT_AI_NOTE.md`](../PROJECT_AI_NOTE.md)。

## 技术栈

- Vue 3 + vue-router 4
- Vite 5
- 无重型 UI 库：手写面板 + 大荒背景 + 全局 Toast
- ESLint 9（flat config）+ Prettier 3

## 快速开始

前置：MySQL 已启动并完成建库（执行后端 `star_user.sql`），后端在 8081 运行。

```bash
npm ci           # 或 npm install
npm run dev      # http://localhost:5173
```

开发服务器把 `/api` 代理到后端，**默认 `http://localhost:8081`**。
前后端不在同一台机器时，在项目根目录新建 `.env.local`：

```
VITE_API_TARGET=http://192.168.x.x:8081
```

也可直接在根目录运行 `start.bat` 一键启动前后端，`pause.bat` 一键停止。

## 脚本

| 命令               | 说明                                  |
| ------------------ | ------------------------------------- |
| `npm run dev`      | 启动开发服务器（端口 5173）            |
| `npm run build`    | 生产构建，产物在 `dist/`               |
| `npm run preview`  | 本地预览构建产物                       |
| `npm run lint`     | ESLint 检查并自动修复                  |
| `npm run format`   | Prettier 格式化 `src`                 |

## 页面

前台（均需登录，路由守卫校验 `ss_token`）：

| 路由           | 页面       | 说明                                       |
| -------------- | ---------- | ------------------------------------------ |
| `/login`       | 登录       | 账号 + 密码（无验证码）                     |
| `/register`    | 注册       | 账号 / 密码 / 确认密码 + Canvas 图形验证码  |
| `/home`        | 功法首页   | 大荒功法库，可按品阶/分类筛选                |
| `/characters`  | 人物介绍   | 天骄榜 + 22 位人物立绘与详情                 |
| `/realms`      | 秘境首页   | 秘境报名/取消 + 8 张秘境封面                 |
| `/quests`      | 任务接取   | 悬赏榜接取，后台完成后发积分                 |
| `/shop`        | 商店兑换   | 积分兑换 24 件宝物，钱包制                   |
| `/auction`     | 拍卖行     | 积分竞拍，冻结/反超/懒结算                   |
| `/cultivation` | 修炼境界   | 参悟典籍/打坐吐纳/渡劫，境界与积分解耦       |
| `/battle`      | 大荒斗法   | 回合制 PvE，4 档对手，功法化技能             |
| `/friends`     | 好友       | 寻访/结交/删除道友                          |
| `/friends/chat`| 论道       | 与道友私聊                                  |
| `/profile`     | 我的主页   | 名帖/积分/境界/成就/背包/战力/动态           |

后台（`/admin/login` 登录，token 存 `ss_admin_token`，仅管理员可进）：

| 路由                     | 页面           |
| ------------------------ | -------------- |
| `/admin/dashboard`       | 数据概览       |
| `/admin/gongfa`          | 功法管理       |
| `/admin/characters`      | 人物管理       |
| `/admin/realms`          | 秘境管理       |
| `/admin/quests`          | 悬赏任务       |
| `/admin/shop`            | 兑换商店       |
| `/admin/auction`         | 拍卖专场       |
| `/admin/cultivations`    | 修炼境界       |
| `/admin/users`           | 修士账号       |

## 目录结构

```
src/
├─ api/                  各模块请求封装（auth/gongfa/character/realm/quest/shop/auction/
│                        cultivation/battle/friend/profile/admin）
├─ composables/          useAuth（登录态）/ useToast（全局提示）
├─ components/           Starfield / Toast / Captcha 等
├─ views/                前台页面 + admin/ 后台页面
├─ router/index.js       路由 + 登录守卫
├─ App.vue               全局背景 + <router-view> + 全局 Toast
├─ style.css             全局样式
└─ main.js               挂载入口
public/
├─ bg.jpeg               大荒背景图
├─ favicon.svg           站点图标
├─ avatars/              人物头像（22）
├─ gongfa/               功法封面（29）
├─ quest/                任务封面（10）
├─ realm/                秘境封面（8）
├─ shop/                 商品宝物图（24）
├─ auction/              拍品图（6）
└─ battle/               斗法对手立绘（4）
```

## 演示账号

`admin / 123456`（后端首次启动由 `DataInitializer` 自动创建，permission=0 为管理员）。
本地需先启动 MySQL、建库并运行后端，方式见根目录 `PROJECT_AI_NOTE.md` 或 `start.bat`。
