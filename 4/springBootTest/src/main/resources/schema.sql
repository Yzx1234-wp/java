-- ============================================================
-- 自动建表（启动幂等，表已存在则跳过）
-- 项目：完美世界 · 大荒功法库
-- ============================================================

-- 1) 用户表
CREATE TABLE IF NOT EXISTS star_user (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  username    VARCHAR(32)  NOT NULL                COMMENT '账号',
  password    VARCHAR(128) NOT NULL                COMMENT '密码（明文存储，演示项目不做加密）',
  nickname    VARCHAR(64)  DEFAULT NULL            COMMENT '昵称',
  avatar      MEDIUMTEXT   DEFAULT NULL            COMMENT '头像图片 data URI（JPG/PNG/WebP，最大1MB）',
  permission  TINYINT      NOT NULL DEFAULT 1      COMMENT '权限：0 管理员 / 1 默认（普通修士）',
  created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='完美世界用户表';

-- 2) 功法分类字典表（首页「类别」筛选的数据源）
CREATE TABLE IF NOT EXISTS gongfa_category (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  code        VARCHAR(32)  NOT NULL                COMMENT '分类编码',
  name        VARCHAR(32)  NOT NULL                COMMENT '分类名称',
  sort_no     INT          NOT NULL DEFAULT 0      COMMENT '排序号（越小越靠前）',
  remark      VARCHAR(255) DEFAULT NULL            COMMENT '分类说明',
  PRIMARY KEY (id),
  UNIQUE KEY uk_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='大荒功法分类字典表';

-- 3) 功法典籍表（首页内容主表）
CREATE TABLE IF NOT EXISTS gongfa (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  name        VARCHAR(64)  NOT NULL                COMMENT '功法名称',
  cat         VARCHAR(32)  NOT NULL                COMMENT '一级分类（功法/宝术/至尊术/剑诀/秘法/身法）',
  tier        VARCHAR(160) DEFAULT NULL            COMMENT '品阶/流派简述',
  glyph       VARCHAR(16)  DEFAULT NULL            COMMENT '卡面图标',
  origin      VARCHAR(64)  DEFAULT NULL            COMMENT '传承来源（对应前端 from）',
  owner       VARCHAR(64)  DEFAULT NULL            COMMENT '修习者',
  rank_score  DECIMAL(4,1) NOT NULL DEFAULT 0      COMMENT '品阶评分（「按品阶」排序用）',
  grade       VARCHAR(16)  NOT NULL DEFAULT '中乘' COMMENT '品阶分级（绝世/绝顶/一流/上乘/中乘）',
  description VARCHAR(600) DEFAULT NULL            COMMENT '功法简介',
  is_hot      TINYINT      NOT NULL DEFAULT 0      COMMENT '是否热门典籍：1 是 0 否',
  created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_name (name),
  KEY idx_cat (cat),
  KEY idx_grade (grade),
  KEY idx_rank (rank_score)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='大荒功法典籍表';

-- 4) 大荒人物志表（人物介绍页内容主表）
CREATE TABLE IF NOT EXISTS world_character (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  name        VARCHAR(64)  NOT NULL                COMMENT '人物姓名',
  title       VARCHAR(64)  DEFAULT NULL            COMMENT '称号（如 荒天帝）',
  glyph       VARCHAR(16)  DEFAULT NULL            COMMENT '卡面图标',
  avatar      VARCHAR(255) DEFAULT NULL            COMMENT '头像图片路径（如 /avatars/shihao.jpg）',
  realm       VARCHAR(64)  DEFAULT NULL            COMMENT '当前境界',
  faction     VARCHAR(64)  DEFAULT NULL            COMMENT '出身/所属势力',
  rank_score  DECIMAL(4,1) NOT NULL DEFAULT 0      COMMENT '实力评分（「按实力」排序用）',
  grade       VARCHAR(16)  NOT NULL DEFAULT '尊者' COMMENT '定位分级（仙帝/准仙帝/仙王/真仙/尊者）',
  quote       VARCHAR(200) DEFAULT NULL            COMMENT '经典语录',
  description VARCHAR(600) DEFAULT NULL            COMMENT '人物简介',
  is_hot      TINYINT      NOT NULL DEFAULT 0      COMMENT '是否热门人物：1 是 0 否',
  created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_name (name),
  KEY idx_faction (faction),
  KEY idx_grade (grade),
  KEY idx_rank (rank_score)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='大荒人物志表';

-- 5) 大荒秘境表（秘境首页内容主表）
CREATE TABLE IF NOT EXISTS secret_realm (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  name        VARCHAR(64)  NOT NULL                COMMENT '秘境名称',
  glyph       VARCHAR(16)  DEFAULT NULL            COMMENT '卡面图标',
  grade       VARCHAR(16)  NOT NULL DEFAULT '上古' COMMENT '秘境等级（仙帝/仙王/真仙/上古）',
  location    VARCHAR(64)  DEFAULT NULL            COMMENT '所在地',
  open_time   VARCHAR(120) DEFAULT NULL            COMMENT '开启时间',
  duration    VARCHAR(32)  DEFAULT NULL            COMMENT '开启时长',
  quota       INT          NOT NULL DEFAULT 0      COMMENT '每期名额（0 表示不限）',
  points      INT          NOT NULL DEFAULT 0      COMMENT '秘境通关奖励积分（后台确认完成后发放）',
  rank_score  DECIMAL(4,1) NOT NULL DEFAULT 0      COMMENT '评级评分（「按评级」排序用）',
  description VARCHAR(600) DEFAULT NULL            COMMENT '秘境介绍',
  is_hot      TINYINT      NOT NULL DEFAULT 0      COMMENT '是否热门秘境：1 是 0 否',
  created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_name (name),
  KEY idx_grade (grade),
  KEY idx_rank (rank_score)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='大荒秘境表';

-- 6) 秘境报名记录表（每期每人限报一次；报名后为待完成，后台点「完成」才发积分）
CREATE TABLE IF NOT EXISTS realm_signup (
  id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  realm_id    BIGINT      NOT NULL                COMMENT '秘境 id',
  username    VARCHAR(32) NOT NULL                COMMENT '报名账号',
  points      INT         NOT NULL DEFAULT 0      COMMENT '报名时留档的通关奖励积分',
  status      VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT '完成状态：PENDING 待完成 / COMPLETED 已完成（积分已发放）',
  signed_at   DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '报名时间',
  completed_at DATETIME   DEFAULT NULL            COMMENT '后台确认完成时间',
  completed_by VARCHAR(32) DEFAULT NULL           COMMENT '确认完成的管理员账号',
  PRIMARY KEY (id),
  UNIQUE KEY uk_realm_user (realm_id, username),
  KEY idx_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='秘境报名记录表';

-- 7) 悬赏任务表（任务接取页内容主表，等级越高积分越多）
CREATE TABLE IF NOT EXISTS quest (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  name        VARCHAR(64)  NOT NULL                COMMENT '任务名称',
  glyph       VARCHAR(16)  DEFAULT NULL            COMMENT '卡面图标',
  grade       VARCHAR(16)  NOT NULL DEFAULT '上古' COMMENT '任务等级（仙帝/仙王/真仙/上古）',
  points      INT          NOT NULL DEFAULT 0      COMMENT '接取奖励积分',
  poster      VARCHAR(64)  DEFAULT NULL            COMMENT '发布方',
  description VARCHAR(600) DEFAULT NULL            COMMENT '任务简介',
  is_hot      TINYINT      NOT NULL DEFAULT 0      COMMENT '是否热门任务：1 是 0 否',
  created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_name (name),
  KEY idx_grade (grade),
  KEY idx_points (points)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='大荒悬赏任务表';

-- 8) 任务接取记录表（每项每人限接一次；接取后为待完成，后台点「完成」才发积分）
CREATE TABLE IF NOT EXISTS quest_accept (
  id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  quest_id    BIGINT      NOT NULL                COMMENT '任务 id',
  username    VARCHAR(32) NOT NULL                COMMENT '接取账号',
  points      INT         NOT NULL DEFAULT 0      COMMENT '接取时留档的奖励积分（完成时按任务最新积分发放）',
  status      VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT '完成状态：PENDING 待完成 / COMPLETED 已完成（积分已发放）',
  accepted_at DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '接取时间',
  completed_at DATETIME   DEFAULT NULL            COMMENT '后台确认完成时间',
  completed_by VARCHAR(32) DEFAULT NULL           COMMENT '确认完成的管理员账号',
  PRIMARY KEY (id),
  UNIQUE KEY uk_quest_user (quest_id, username),
  KEY idx_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='任务接取记录表';

-- ============================================================
-- 9) 老库增量迁移：「后台点完成才加积分」（2026-11-09）
--    新库由上面的 CREATE TABLE 直接建出；本节只给旧表补列，幂等可重复执行。
--    MySQL 8 无 ADD COLUMN IF NOT EXISTS，故用 information_schema + 预处理语句判断。
--    ⚠ 必须在 data.sql 之前执行（data.sql 的秘境种子数据已带 points 列）。
-- ============================================================

-- 9.1) 秘境主表：通关奖励积分（旧库补列后按等级补默认值）
SET @cnt := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'secret_realm' AND COLUMN_NAME = 'points');
SET @ddl := IF(@cnt = 0,
  'ALTER TABLE secret_realm ADD COLUMN points INT NOT NULL DEFAULT 0 COMMENT ''秘境通关奖励积分（后台确认完成后发放）''',
  'DO 0');
PREPARE pw_stmt FROM @ddl;
EXECUTE pw_stmt;
DEALLOCATE PREPARE pw_stmt;
SET @ddl := IF(@cnt = 0,
  'UPDATE secret_realm SET points = CASE grade WHEN ''仙帝'' THEN 1000 WHEN ''仙王'' THEN 600 WHEN ''真仙'' THEN 300 ELSE 100 END WHERE points = 0',
  'DO 0');
PREPARE pw_stmt FROM @ddl;
EXECUTE pw_stmt;
DEALLOCATE PREPARE pw_stmt;

-- 9.2) 任务接取记录：完成状态 / 完成时间 / 确认人
SET @need_status := (SELECT COUNT(*) FROM information_schema.COLUMNS
                     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'quest_accept' AND COLUMN_NAME = 'status');
SET @ddl := IF(@need_status = 0,
  'ALTER TABLE quest_accept ADD COLUMN status VARCHAR(16) NOT NULL DEFAULT ''PENDING'' COMMENT ''完成状态：PENDING 待完成 / COMPLETED 已完成（积分已发放）''',
  'DO 0');
PREPARE pw_stmt FROM @ddl;
EXECUTE pw_stmt;
DEALLOCATE PREPARE pw_stmt;

SET @cnt := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'quest_accept' AND COLUMN_NAME = 'completed_at');
SET @ddl := IF(@cnt = 0,
  'ALTER TABLE quest_accept ADD COLUMN completed_at DATETIME DEFAULT NULL COMMENT ''后台确认完成时间''',
  'DO 0');
PREPARE pw_stmt FROM @ddl;
EXECUTE pw_stmt;
DEALLOCATE PREPARE pw_stmt;

SET @cnt := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'quest_accept' AND COLUMN_NAME = 'completed_by');
SET @ddl := IF(@cnt = 0,
  'ALTER TABLE quest_accept ADD COLUMN completed_by VARCHAR(32) DEFAULT NULL COMMENT ''确认完成的管理员账号''',
  'DO 0');
PREPARE pw_stmt FROM @ddl;
EXECUTE pw_stmt;
DEALLOCATE PREPARE pw_stmt;

-- 旧规则是「接取即发积分」，补列时把存量记录直接置为已完成，避免修士积分凭空消失
SET @ddl := IF(@need_status = 0,
  'UPDATE quest_accept SET status = ''COMPLETED'', completed_at = COALESCE(completed_at, accepted_at) WHERE status IS NULL OR status <> ''COMPLETED''',
  'DO 0');
PREPARE pw_stmt FROM @ddl;
EXECUTE pw_stmt;
DEALLOCATE PREPARE pw_stmt;

-- 9.3) 秘境报名记录：奖励积分 / 完成状态 / 完成时间 / 确认人
SET @cnt := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'realm_signup' AND COLUMN_NAME = 'points');
SET @ddl := IF(@cnt = 0,
  'ALTER TABLE realm_signup ADD COLUMN points INT NOT NULL DEFAULT 0 COMMENT ''报名时留档的通关奖励积分''',
  'DO 0');
PREPARE pw_stmt FROM @ddl;
EXECUTE pw_stmt;
DEALLOCATE PREPARE pw_stmt;

SET @need_realm_status := (SELECT COUNT(*) FROM information_schema.COLUMNS
                           WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'realm_signup' AND COLUMN_NAME = 'status');
SET @ddl := IF(@need_realm_status = 0,
  'ALTER TABLE realm_signup ADD COLUMN status VARCHAR(16) NOT NULL DEFAULT ''PENDING'' COMMENT ''完成状态：PENDING 待完成 / COMPLETED 已完成（积分已发放）''',
  'DO 0');
PREPARE pw_stmt FROM @ddl;
EXECUTE pw_stmt;
DEALLOCATE PREPARE pw_stmt;

SET @cnt := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'realm_signup' AND COLUMN_NAME = 'completed_at');
SET @ddl := IF(@cnt = 0,
  'ALTER TABLE realm_signup ADD COLUMN completed_at DATETIME DEFAULT NULL COMMENT ''后台确认完成时间''',
  'DO 0');
PREPARE pw_stmt FROM @ddl;
EXECUTE pw_stmt;
DEALLOCATE PREPARE pw_stmt;

SET @cnt := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'realm_signup' AND COLUMN_NAME = 'completed_by');
SET @ddl := IF(@cnt = 0,
  'ALTER TABLE realm_signup ADD COLUMN completed_by VARCHAR(32) DEFAULT NULL COMMENT ''确认完成的管理员账号''',
  'DO 0');
PREPARE pw_stmt FROM @ddl;
EXECUTE pw_stmt;
DEALLOCATE PREPARE pw_stmt;

-- 旧规则下报名从不发积分，存量报名记录标记为已完成（积分保持 0），总积分不变
SET @ddl := IF(@need_realm_status = 0,
  'UPDATE realm_signup SET status = ''COMPLETED'', completed_at = COALESCE(completed_at, signed_at) WHERE status IS NULL OR status = ''PENDING''',
  'DO 0');
PREPARE pw_stmt FROM @ddl;
EXECUTE pw_stmt;
DEALLOCATE PREPARE pw_stmt;

-- ============================================================
-- 12) 用户权限列迁移（2026-11-16 新增）
--     star_user 补 permission 列（0 管理员 / 1 默认），旧库补列后存量账号
--     均为 1（普通修士），管理员账号由 DataInitializer 启动时强制置 0。
-- ============================================================

SET @cnt := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'star_user' AND COLUMN_NAME = 'permission');
SET @ddl := IF(@cnt = 0,
  'ALTER TABLE star_user ADD COLUMN permission TINYINT NOT NULL DEFAULT 1 COMMENT ''权限：0 管理员 / 1 默认（普通修士）''',
  'DO 0');
PREPARE pw_stmt FROM @ddl;
EXECUTE pw_stmt;
DEALLOCATE PREPARE pw_stmt;

-- 12.1) 用户头像列迁移（2026-12-11 新增，老库自动补列）
SET @cnt := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'star_user' AND COLUMN_NAME = 'avatar');
SET @ddl := IF(@cnt = 0,
  'ALTER TABLE star_user ADD COLUMN avatar MEDIUMTEXT DEFAULT NULL COMMENT ''头像图片 data URI（JPG/PNG/WebP，最大1MB）''',
  'DO 0');
PREPARE pw_stmt FROM @ddl;
EXECUTE pw_stmt;
DEALLOCATE PREPARE pw_stmt;

-- 顺带把旧库的密码列注释改为「明文存储」（列类型不变，无需动数据，DataInitializer 会做明文迁移）
SET @ddl := 'ALTER TABLE star_user MODIFY COLUMN password VARCHAR(128) NOT NULL COMMENT ''密码（明文存储，演示项目不做加密）''';
PREPARE pw_stmt FROM @ddl;
EXECUTE pw_stmt;
DEALLOCATE PREPARE pw_stmt;

-- ============================================================
-- 10) 修炼境界：修为 / 参悟 / 渡劫突破（2026-11-16 新增）
--     境界不由积分决定：修为只来自「参悟功法」与「打坐吐纳」，
--     修为积满后需本人主动「冲击境界」渡劫，成功才晋升，失败折损修为。
-- ============================================================

-- 10.1) 修士修炼档案（一人一条，首次访问修炼境界页时创建）
CREATE TABLE IF NOT EXISTS user_cultivation (
  id                 BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  username           VARCHAR(32) NOT NULL                COMMENT '账号',
  realm_index        INT         NOT NULL DEFAULT 0      COMMENT '当前境界序号（0=搬血 … 17=仙帝）',
  exp                INT         NOT NULL DEFAULT 0      COMMENT '本境已积修为（突破后结转溢出部分）',
  total_exp          INT         NOT NULL DEFAULT 0      COMMENT '历史累计修为（只增不减，用于展示）',
  breakthrough_count INT         NOT NULL DEFAULT 0      COMMENT '成功突破次数',
  fail_count         INT         NOT NULL DEFAULT 0      COMMENT '渡劫失败次数',
  last_meditate_at   DATETIME    DEFAULT NULL            COMMENT '上次打坐吐纳时间（冷却判定）',
  created_at         DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at         DATETIME    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_cult_user (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='修士修炼档案（境界/修为）';

-- 10.2) 功法参悟记录（每部典籍每人仅可参悟一次，是修为的主要来源）
CREATE TABLE IF NOT EXISTS gongfa_comprehend (
  id             BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  username       VARCHAR(32) NOT NULL                COMMENT '账号',
  gongfa_id      BIGINT      NOT NULL                COMMENT '功法 id',
  exp_gain       INT         NOT NULL DEFAULT 0      COMMENT '本次参悟所得修为',
  comprehended_at DATETIME   DEFAULT CURRENT_TIMESTAMP COMMENT '参悟时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_cult_gongfa (username, gongfa_id),
  KEY idx_cult_user (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='功法参悟记录';

-- 10.3) 修炼记录（参悟 / 吐纳 / 突破 / 失败 留痕，页面时间线数据源）
CREATE TABLE IF NOT EXISTS cultivation_log (
  id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  username    VARCHAR(32) NOT NULL                COMMENT '账号',
  type        VARCHAR(16) NOT NULL                COMMENT '类型：COMPREHEND 参悟 / MEDITATE 吐纳 / BREAKTHROUGH 突破 / FAIL 失败',
  title       VARCHAR(120) NOT NULL               COMMENT '标题',
  detail      VARCHAR(255) DEFAULT NULL           COMMENT '细节说明',
  exp_delta   INT         NOT NULL DEFAULT 0      COMMENT '修为变化（可为负）',
  realm_index INT         NOT NULL DEFAULT 0      COMMENT '发生时的境界序号',
  created_at  DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间',
  PRIMARY KEY (id),
  KEY idx_cult_log_user (username, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='修炼记录';

-- ============================================================
-- 11) 商店兑换（2026-11-16 新增）
--     用积分兑换丹药 / 法宝 / 武器 / 高级功法；
--     积分口径改为「可用积分 = 累计获得 - 已兑换消耗」，由 shop_order 记账，
--     quest_accept / realm_signup 的发放记录仍是积分来源，不做修改。
-- ============================================================

-- 11.1) 宝库商品（丹药 / 法宝 / 武器 / 高级功法）
CREATE TABLE IF NOT EXISTS shop_item (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  name        VARCHAR(64)  NOT NULL                COMMENT '商品名称',
  category    VARCHAR(16)  NOT NULL                COMMENT '分类：丹药 / 法宝 / 武器 / 高级功法',
  grade       VARCHAR(16)  NOT NULL DEFAULT '上乘'  COMMENT '品阶（绝世/绝顶/一流/上乘/中乘）',
  glyph       VARCHAR(16)  DEFAULT NULL            COMMENT '卡面图标',
  price       INT          NOT NULL DEFAULT 0      COMMENT '兑换所需积分',
  stock       INT          NOT NULL DEFAULT 0      COMMENT '库存件数（0 表示不限量）',
  sold        INT          NOT NULL DEFAULT 0      COMMENT '已兑换件数',
  description VARCHAR(600) DEFAULT NULL            COMMENT '商品简介',
  sort_no     INT          NOT NULL DEFAULT 0      COMMENT '排序号（越小越靠前）',
  is_hot      TINYINT      NOT NULL DEFAULT 0      COMMENT '是否热门：1 是 0 否',
  created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_shop_name (name),
  KEY idx_shop_cat (category),
  KEY idx_shop_price (price)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='大荒宝库商品表';

-- 11.2) 兑换记录（同时是积分消耗账本：可用积分 = 累计获得 - 本表 price 之和 - 竞拍冻结）
--       item_id 可空：拍卖行成交的拍品可能不关联宝库商品（走名称留档，2026-11-23 放开）
CREATE TABLE IF NOT EXISTS shop_order (
  id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  username    VARCHAR(32) NOT NULL                COMMENT '兑换账号',
  item_id     BIGINT      DEFAULT NULL            COMMENT '商品 id（拍卖成交未关联商品时为空）',
  item_name   VARCHAR(64) NOT NULL                COMMENT '商品名称（留档，商品改名不影响记录）',
  category    VARCHAR(16) NOT NULL                COMMENT '商品分类（留档）',
  price       INT         NOT NULL DEFAULT 0      COMMENT '实际扣除的积分',
  created_at  DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '兑换时间',
  PRIMARY KEY (id),
  KEY idx_shop_order_user (username, created_at),
  KEY idx_shop_order_item (item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='宝库兑换记录（积分消耗账本）';

-- ============================================================
-- 13) 好友 / 聊天（2026-11-20 新增；2026-11-23 移除好友对战 friend_battle 表）
--     好友申请通过后双向写 friend；聊天为站内私信（轮询拉取）。
-- ============================================================

-- 13.1) 好友关系（双向各一行，便于按 owner 直接查列表）
CREATE TABLE IF NOT EXISTS friend (
  id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  owner      VARCHAR(32) NOT NULL                COMMENT '持有人账号',
  friend     VARCHAR(32) NOT NULL                COMMENT '好友账号',
  created_at DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '结交时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_friend_pair (owner, friend)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='好友关系表';

-- 13.2) 好友申请（同一对人只保留一条，重复申请复用并改回 PENDING）
CREATE TABLE IF NOT EXISTS friend_request (
  id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  from_user  VARCHAR(32) NOT NULL                COMMENT '发起人账号',
  to_user    VARCHAR(32) NOT NULL                COMMENT '接收人账号',
  status     VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING 待处理 / ACCEPTED 已通过 / DECLINED 已拒绝',
  created_at DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '发起时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_friend_req (from_user, to_user)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='好友申请表';

-- 13.3) 站内聊天私信（is_read 供未读角标统计）
CREATE TABLE IF NOT EXISTS chat_message (
  id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键（增量拉取游标）',
  sender     VARCHAR(32)  NOT NULL                COMMENT '发送人账号',
  receiver   VARCHAR(32)  NOT NULL                COMMENT '接收人账号',
  content    VARCHAR(500) NOT NULL                COMMENT '消息内容',
  is_read    TINYINT      NOT NULL DEFAULT 0      COMMENT '是否已读：1 已读 / 0 未读',
  created_at DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
  PRIMARY KEY (id),
  KEY idx_chat_pair (sender, receiver, id),
  KEY idx_chat_unread (receiver, is_read)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='好友聊天私信表';


-- ============================================================
-- 14) 万宝拍卖行（2026-11-23 新增）
--     拍品倒计时竞拍；出价冻结积分（auction_bid ACTIVE 之和），
--     被反超自动解冻（置 OUTBID），截拍懒结算：
--     最高价者得 → 冻结转 shop_order 实扣（进「我的背包」），无人出价流拍。
--     可用积分 = 任务/秘境累计发放 - 商店兑换消耗 - 竞拍冻结。
-- ============================================================

-- 14.1) 拍品（专场）
CREATE TABLE IF NOT EXISTS auction_lot (
  id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  item_id      BIGINT       DEFAULT NULL            COMMENT '关联宝库商品 id（可空，成交后进背包聚合用）',
  item_name    VARCHAR(50)  NOT NULL                COMMENT '拍品名称',
  category     VARCHAR(16)  NOT NULL                COMMENT '分类：丹药 / 法宝 / 武器 / 高级功法',
  grade        VARCHAR(16)  NOT NULL                COMMENT '品阶：绝世/绝顶/一流/上乘/中乘',
  glyph        VARCHAR(8)   DEFAULT '✦'             COMMENT '卡面图标',
  description  VARCHAR(300) DEFAULT NULL            COMMENT '拍品简介',
  start_price  INT          NOT NULL DEFAULT 100    COMMENT '起拍价（积分）',
  step_price   INT          NOT NULL DEFAULT 10     COMMENT '加价幅度（积分）',
  current_price INT         DEFAULT NULL            COMMENT '当前最高出价（无人出价为 NULL）',
  top_user     VARCHAR(32)  DEFAULT NULL            COMMENT '当前最高出价人账号',
  bid_count    INT          NOT NULL DEFAULT 0      COMMENT '出价人次',
  status       VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE 竞拍中 / SETTLED 已成交 / FAILED 流拍',
  start_at     DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '开拍时间',
  end_at       DATETIME     NOT NULL                COMMENT '截拍时间',
  winner       VARCHAR(32)  DEFAULT NULL            COMMENT '得主账号（成交后回填）',
  settle_price INT          DEFAULT NULL            COMMENT '成交价',
  settled_at   DATETIME     DEFAULT NULL            COMMENT '结算时间',
  created_at   DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '上新时间',
  PRIMARY KEY (id),
  KEY idx_lot_status (status, end_at),
  KEY idx_lot_winner (winner)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='万宝拍卖行拍品表';

-- 14.2) 出价记录（同时是积分冻结账本）
CREATE TABLE IF NOT EXISTS auction_bid (
  id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  lot_id     BIGINT      NOT NULL                COMMENT '拍品 id',
  lot_name   VARCHAR(50) DEFAULT NULL            COMMENT '拍品名称（留档）',
  username   VARCHAR(32) NOT NULL                COMMENT '出价人账号',
  price      INT         NOT NULL                COMMENT '出价积分',
  status     VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE 冻结中 / OUTBID 被反超已解冻 / WON 已成交实扣',
  created_at DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '出价时间',
  PRIMARY KEY (id),
  KEY idx_bid_user (username, status),
  KEY idx_bid_lot (lot_id, status, price)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='万宝拍卖行出价表（积分冻结账本）';

-- ============================================================
-- 15) 战力体系与物品使用（2026-11-25 新增）
--     总战力 = 境界基础战力（(境界序号+1)*100）+ 装备武器战力 + 丹药限时增益；
--     武器按品阶给战力（绝世600/绝顶360/一流180/上乘90/中乘40），使用即装备、再点卸下，不消耗；
--     丹药每种效果不同，服一枚消耗一枚（消耗账本 = item_use_log）。
-- ============================================================

-- 15.1) 武器装备位（每账号一件，使用武器即装备 / 卸下）
CREATE TABLE IF NOT EXISTS user_equip (
  id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  username    VARCHAR(32) NOT NULL                COMMENT '账号',
  item_id     BIGINT      NOT NULL                COMMENT '装备中的武器商品 id',
  item_name   VARCHAR(64) NOT NULL                COMMENT '武器名（留档）',
  equipped_at DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '装备时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_equip (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='武器装备位（每账号一件）';

-- 15.2) 物品使用留痕（兼丹药消耗账本：某丹药剩余 = 兑换件数 - 本表使用件数）
CREATE TABLE IF NOT EXISTS item_use_log (
  id           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  username     VARCHAR(32) NOT NULL                COMMENT '账号',
  item_id      BIGINT      DEFAULT NULL            COMMENT '商品 id',
  item_name    VARCHAR(64) NOT NULL                COMMENT '物品名（留档）',
  effect_type  VARCHAR(16) NOT NULL                COMMENT '效果类型：POWER 战力增益 / EXP 修为入账',
  effect_value INT         NOT NULL DEFAULT 0      COMMENT '效果数值（战力值或修为值）',
  used_at      DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '使用时间',
  expires_at   DATETIME    DEFAULT NULL            COMMENT '失效时间（null=即时生效型）',
  PRIMARY KEY (id),
  KEY idx_use_user (username, item_id),
  KEY idx_use_expire (username, effect_type, expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='物品使用留痕（丹药消耗账本）';

-- ============================================================
-- 16) 大荒斗法（2026-11-25 新增）
--     回合制 PvE：玩家攻击=账号总战力、血量=1000+战力×2；已参悟功法变技能（品阶定倍率），
--     装备武器给专属武器技；丹药战斗中真实消耗（战力丹增益 / 修为丹回血）；
--     暴击 15%×1.8、敌方闪避 8%、连击追击、敌方残血狂暴；得胜奖励修为入账问道台。
-- ============================================================
CREATE TABLE IF NOT EXISTS battle_log (
  id             BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  username       VARCHAR(32) NOT NULL                COMMENT '账号',
  opponent_name  VARCHAR(32) NOT NULL                COMMENT '对手名称（留档）',
  opponent_tier  VARCHAR(16) NOT NULL                COMMENT '对手档位（留档）',
  result         VARCHAR(8)  NOT NULL                COMMENT '结果：WIN / LOSE / FLEE',
  rounds         INT         NOT NULL DEFAULT 0      COMMENT '经历回合数',
  player_hp_left INT         NOT NULL DEFAULT 0      COMMENT '结束时玩家剩余血量',
  exp_gain       INT         NOT NULL DEFAULT 0      COMMENT '得胜修为奖励',
  power_snapshot INT         NOT NULL DEFAULT 0      COMMENT '开战时总战力快照',
  created_at     DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '战斗时间',
  PRIMARY KEY (id),
  KEY idx_battle_user (username, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='大荒斗法战绩留痕';

-- ============================================================
-- 17) 每日签到 + 日常任务（2026-12-11 新增）
--     签到：每账号每日一次，连续签到奖励递增，积分计入 earned；
--     日常任务：引导玩遍各模块（参悟/吐纳/悬赏/秘境/宝库/斗法/论道/竞拍），
--     当日完成对应行为后可在签到页领取积分，每任务每日一次。
--     points 与 quest_accept/realm_signup 的发放同口径，计入可用积分来源。
-- ============================================================
-- 17.1) 签到记录（每账号每日一行）
CREATE TABLE IF NOT EXISTS daily_checkin (
  id           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  username     VARCHAR(32) NOT NULL                COMMENT '账号',
  checkin_date DATE        NOT NULL                COMMENT '签到日期',
  streak       INT         NOT NULL DEFAULT 1      COMMENT '连续签到天数（断签重头计）',
  points       INT         NOT NULL DEFAULT 0      COMMENT '本次签到获得的积分',
  created_at   DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '签到时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_checkin_user_date (username, checkin_date),
  KEY idx_checkin_user (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='每日签到记录（积分来源账本）';

-- 17.2) 日常任务领取记录（每账号每任务每日一行，存在即已领取）
CREATE TABLE IF NOT EXISTS daily_task_log (
  id           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  username     VARCHAR(32) NOT NULL                COMMENT '账号',
  task_code    VARCHAR(32) NOT NULL                COMMENT '任务编码（对应 DailyQuests 配置）',
  task_date    DATE        NOT NULL                COMMENT '完成日期',
  points       INT         NOT NULL DEFAULT 0      COMMENT '领取的积分',
  claimed_at   DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '领取时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_task_user_date (username, task_code, task_date),
  KEY idx_task_user (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='日常任务领取记录（积分来源账本）';
