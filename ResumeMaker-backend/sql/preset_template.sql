-- 预设标准简历模板
-- 请在 resume_maker 数据库中执行

USE resume_maker;

-- 插入系统模板
INSERT INTO `resume_template` (`name`, `description`, `cover_image`, `layout_config`, `style_config`, `is_system`, `created_by`)
VALUES ('标准简历模板', '适用于大多数求职场景的标准简历格式，包含基本信息、教育经历、工作经历、项目经历、专业技能和个人优势六大模块。', NULL,
        '{"columns": 1, "pageMargin": 40}',
        '{"fontFamily": "Microsoft YaHei", "fontSize": 14, "primaryColor": "#2E3440", "lineHeight": 1.6}',
        1, NULL);

SET @tpl_id = LAST_INSERT_ID();

-- 基本信息模块
INSERT INTO `template_module` (`template_id`, `module_type`, `module_name`, `order_index`, `config_json`)
VALUES (1, 'BASIC', '基本信息', 0,
        '{"name":"","phone":"","email":"","location":"","summary":"","targetPosition":"","gender":"","github":"","portfolio":""}');

-- 教育经历模块
INSERT INTO `template_module` (`template_id`, `module_type`, `module_name`, `order_index`, `config_json`)
VALUES (1, 'EDUCATION', '教育经历', 1,
        '[{"school":"","degree":"","major":"","startTime":"","endTime":"","description":""}]');

-- 工作经历模块
INSERT INTO `template_module` (`template_id`, `module_type`, `module_name`, `order_index`, `config_json`)
VALUES (1, 'WORK', '工作经历', 2,
        '[{"company":"","position":"","startTime":"","endTime":"","content":""}]');

-- 项目经历模块
INSERT INTO `template_module` (`template_id`, `module_type`, `module_name`, `order_index`, `config_json`)
VALUES (1, 'PROJECT', '项目经历', 3,
        '[{"projectName":"","role":"","startTime":"","endTime":"","description":""}]');

-- 专业技能模块
INSERT INTO `template_module` (`template_id`, `module_type`, `module_name`, `order_index`, `config_json`)
VALUES (1, 'SKILL', '专业技能', 4,
        '""');

-- 个人优势模块
INSERT INTO `template_module` (`template_id`, `module_type`, `module_name`, `order_index`, `config_json`)
VALUES (1, 'STRENGTH', '个人优势', 5,
        '[{"title":"","content":""}]');
