-- ============================================================
-- 初始化测试数据
-- ============================================================
USE container_yard;

-- 堆场区域（创建后自动生成堆位）
INSERT INTO t_yard_zone (zone_code, zone_name, zone_type, bay_count, row_count, tier_count, active, remark, create_time, update_time, create_by, update_by) VALUES
('A', 'A区-重箱区', 'HEAVY', 20, 6, 5, 1, '重箱堆存区，靠近岸桥侧', NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('B', 'B区-重箱区', 'HEAVY', 20, 6, 5, 1, '重箱堆存区', NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('C', 'C区-空箱区', 'EMPTY', 25, 6, 5, 1, '空箱堆存区，可堆高层', NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('D', 'D区-冷藏区', 'REEFER', 10, 4, 4, 1, '冷藏箱专用区，配冷藏插座', NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('E', 'E区-危险品区', 'DANGEROUS', 5, 3, 3, 1, '危险品箱隔离区', NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('F', 'F区-临时区', 'TEMP', 10, 4, 4, 1, '临时堆放区/超限箱', NOW(), NOW(), 'SYSTEM', 'SYSTEM');

-- 费率配置
INSERT INTO t_fee_rate (fee_code, fee_name, fee_type, container_type, unit_price, unit, free_qty, free_unit, step1_rate, step1_start, step1_end, step2_rate, step2_start, step2_end, step3_rate, step3_start, active, remark, create_time, update_time, create_by, update_by) VALUES
('LOAD-20', '20尺装卸费', 'LOADING', '20GP', 150.0000, 'MOVE', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 1, '20英尺集装箱装卸费', NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('LOAD-40', '40尺装卸费', 'LOADING', '40GP', 225.0000, 'MOVE', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 1, '40英尺装卸费，40HQ同价', NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('LIFT-20', '20尺吊箱费', 'LIFTING', '20GP', 50.0000, 'LIFT', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 1, '20英尺单次吊箱作业', NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('LIFT-40', '40尺吊箱费', 'LIFTING', '40GP', 75.0000, 'LIFT', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 1, '40英尺单次吊箱作业', NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('SHIFT-20', '20尺搬移费', 'SHIFTING', '20GP', 80.0000, 'MOVE', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 1, '20英尺翻箱/搬移作业费', NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('SHIFT-40', '40尺搬移费', 'SHIFTING', '40GP', 120.0000, 'MOVE', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 1, '40英尺翻箱/搬移作业费', NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('STOR-20-L', '20尺重箱堆存费', 'STORAGE', '20GP', 3.0000, 'DAY', 5, 'DAY', 5.0000, 6, 10, 8.0000, 11, 20, 12.0000, 21, 1, '20尺重箱：免堆5天，6-10天5元/天，11-20天8元，超20天12元', NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('STOR-40-L', '40尺重箱堆存费', 'STORAGE', '40GP', 4.5000, 'DAY', 5, 'DAY', 7.5000, 6, 10, 12.0000, 11, 20, 18.0000, 21, 1, '40尺重箱：免堆5天，阶梯加价', NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('STOR-20-E', '20尺空箱堆存费', 'STORAGE', '20GP', 1.5000, 'DAY', 7, 'DAY', 3.0000, 8, 15, 5.0000, 16, 30, 8.0000, 31, 1, '20尺空箱：免堆7天', NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('STOR-40-E', '40尺空箱堆存费', 'STORAGE', '40GP', 2.2500, 'DAY', 7, 'DAY', 4.5000, 8, 15, 7.5000, 16, 30, 12.0000, 31, 1, '40尺空箱：免堆7天', NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('GATE-IN', '进场闸口费', 'GATE', NULL, 30.0000, 'MOVE', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 1, '闸口验放服务费', NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('INSP-GEN', '普通查验费', 'INSPECTION', NULL, 200.0000, 'TIME', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 1, '人工查验服务费', NOW(), NOW(), 'SYSTEM', 'SYSTEM');

-- 设备档案
INSERT INTO t_equipment (equipment_no, equipment_name, equipment_type, manufacturer, model, lifting_capacity, current_zone, status, operator, total_working_hours, create_time, update_time, create_by, update_by) VALUES
('RTG-001', '1号龙门吊', 'RTG', 'ZPMC', 'ZPMC-RTG-40T', 40.50, 'A', 'IDLE', '张司机', 5820, NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('RTG-002', '2号龙门吊', 'RTG', 'ZPMC', 'ZPMC-RTG-40T', 40.50, 'A', 'WORKING', '李司机', 6120, NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('RTG-003', '3号龙门吊', 'RTG', 'ZPMC', 'ZPMC-RTG-40T', 40.50, 'B', 'IDLE', '王司机', 3900, NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('RTG-004', '4号龙门吊', 'RTG', 'ZPMC', 'ZPMC-RTG-40T', 40.50, 'C', 'IDLE', '赵司机', 4100, NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('ECH-001', '1号空箱堆高机', 'ECH', 'KALMAR', 'DCF100-45E', 10.00, 'C', 'IDLE', '孙司机', 2200, NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('FL-001', '1号正面吊', 'FL', 'KALMAR', 'DRF450-60S5', 45.00, 'F', 'IDLE', '周司机', 3100, NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('REACH-001', '1号Reach Stacker', 'REACH', 'LIEBHERR', 'LRS545', 45.00, 'F', 'IDLE', '吴司机', 1800, NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('STS-001', '1号岸桥', 'STS', 'ZPMC', 'ZPMC-STS-65T', 65.00, NULL, 'IDLE', '郑司机', 8900, NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('STS-002', '2号岸桥', 'STS', 'ZPMC', 'ZPMC-STS-65T', 65.00, NULL, 'MAINTENANCE', NULL, 9200, NOW(), NOW(), 'SYSTEM', 'SYSTEM');

-- 船舶航次
INSERT INTO t_vessel_voyage (vessel_name, vessel_code, vessel_imo, vessel_flag, inbound_voyage, outbound_voyage, line_code, line_name, terminal_code,
    eta, etb, etd, cutoff_time, doc_cutoff, dg_cutoff, reefer_cutoff,
    total_teu, total_feu, load_teu, discharge_teu, status, create_time, update_time, create_by, update_by) VALUES
('COSCO SHIPPING UNIVERSE', 'CSUNI', '9795658', 'HONGKONG', 'EU-001E', 'EU-002W', 'AEX1', '亚欧快线1号', 'T1',
    DATE_ADD(NOW(), INTERVAL 2 DAY), DATE_ADD(NOW(), INTERVAL 3 DAY), DATE_ADD(NOW(), INTERVAL 5 DAY),
    DATE_ADD(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 20 HOUR), DATE_ADD(NOW(), INTERVAL 18 HOUR), DATE_ADD(NOW(), INTERVAL 22 HOUR),
    4200, 2100, 2000, 2200, 'PLANNED', NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('MSC OSCAR', 'MSCOSC', '9703308', 'PANAMA', 'PAC-045N', 'PAC-046S', 'TP20', '跨太平洋20号', 'T2',
    DATE_ADD(NOW(), INTERVAL 5 DAY), DATE_ADD(NOW(), INTERVAL 6 DAY), DATE_ADD(NOW(), INTERVAL 8 DAY),
    DATE_ADD(NOW(), INTERVAL 4 DAY), DATE_ADD(NOW(), INTERVAL 3 DAY + INTERVAL 20 HOUR), DATE_ADD(NOW(), INTERVAL 3 DAY + INTERVAL 18 HOUR), DATE_ADD(NOW(), INTERVAL 4 DAY + INTERVAL 1 HOUR),
    3800, 1900, 1800, 2000, 'PLANNED', NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('MAERSK EMDEN', 'MAREM', '9526801', 'DENMARK', 'AE15-112', 'AE15-113', 'AE15', '欧线15号', 'T1',
    DATE_SUB(NOW(), INTERVAL 1 DAY), NOW(), DATE_ADD(NOW(), INTERVAL 2 DAY),
    DATE_SUB(NOW(), INTERVAL 2 HOUR), DATE_SUB(NOW(), INTERVAL 4 HOUR), DATE_SUB(NOW(), INTERVAL 5 HOUR), DATE_SUB(NOW(), INTERVAL 3 HOUR),
    5000, 2500, 2400, 2600, 'BERTHED', NOW(), NOW(), 'SYSTEM', 'SYSTEM');

-- 船期作业计划
INSERT INTO t_vessel_plan (plan_no, plan_type, vessel_code, vessel_name, inbound_voyage, outbound_voyage, direction, batch_no,
    plan_start, plan_end, plan_count, actual_count, status, operator, remark,
    create_time, update_time, create_by, update_by) VALUES
('VP-202606001', 'LOAD_PLAN', 'CSUNI', 'COSCO SHIPPING UNIVERSE', 'EU-001E', 'EU-002W', 'IN', 'BATCH-A01',
    DATE_ADD(NOW(), INTERVAL 2 DAY), DATE_ADD(NOW(), INTERVAL 2 DAY + INTERVAL 8 HOUR), 200, 0, 'PUBLISHED', '调度员甲', '欧盟线装船第1批次',
    NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('VP-202606002', 'LOAD_PLAN', 'CSUNI', 'COSCO SHIPPING UNIVERSE', 'EU-001E', 'EU-002W', 'IN', 'BATCH-A02',
    DATE_ADD(NOW(), INTERVAL 2 DAY + INTERVAL 8 HOUR), DATE_ADD(NOW(), INTERVAL 2 DAY + INTERVAL 16 HOUR), 200, 0, 'PUBLISHED', '调度员甲', '欧盟线装船第2批次',
    NOW(), NOW(), 'SYSTEM', 'SYSTEM'),
('VP-202606003', 'DISCHARGE_PLAN', 'MAREM', 'MAERSK EMDEN', 'AE15-112', 'AE15-113', 'OUT', 'BATCH-M01',
    NOW(), DATE_ADD(NOW(), INTERVAL 12 HOUR), 500, 180, 'EXECUTING', '调度员乙', '马士基卸船疏港批次',
    NOW(), NOW(), 'SYSTEM', 'SYSTEM');
