# 海运集装箱堆场与闸口作业管理系统

> 港口 / 物流堆场集装箱进出、堆存与闸口验放后端服务

---

## 一、工程组织

### 1.1 模块总览

```
container-yard/                          # 父工程 (POM)
├── yard-common/                         # 公共模块
│   ├── entity/         基础实体(BaseEntity)
│   ├── enums/          全局枚举(箱型/状态/区域/设备/费用等)
│   ├── annotation/     幂等@Idempotent / 分布式锁@DistributedLock
│   ├── aspect/         幂等切面 + 分布式锁切面(Redisson实现)
│   ├── statemachine/   通用状态机抽象(接口+抽象模板)
│   ├── result/         Result / PageResult 统一返回
│   ├── exception/      BusinessException + 全局异常处理
│   ├── config/         MyBatis-Plus配置、Jackson配置
│   └── constant/       YardConstants 全局常量
│
├── yard-container/                      # 箱货档案模块
│   ├── entity/         Container / ContainerTrack
│   ├── dto/            Create / Update / Query DTO
│   ├── mapper/         MyBatis-Plus Mapper
│   ├── service/        ContainerService (CRUD + 在堆/出堆/搬移)
│   └── controller/     ContainerController (REST API)
│
├── yard-gate/                           # 闸口验放模块
│   ├── statemachine/   GatePassStateMachine + GatePassEventEnum
│   ├── entity/         GatePass / GateAppointment / EirDocument
│   ├── dto/            GatePassCreateDTO / EventDTO / AppointmentDTO
│   ├── mapper/         3个Mapper
│   ├── service/        GateService (验放状态机驱动 + 预约 + EIR)
│   └── controller/     GateController
│
├── yard-yard/                           # 堆场堆位模块 ⭐核心
│   ├── algorithm/      SlotAllocator (堆位打分分配) + SlotAllocation
│   ├── entity/         YardZone / YardSlot / ShiftOrder
│   ├── mapper/         3个Mapper
│   ├── service/        YardService (区域/堆位/翻箱/地图/统计)
│   └── controller/     YardController
│
├── yard-vessel/                         # 船期计划模块
│   ├── entity/         VesselVoyage / VesselPlan
│   ├── mapper/         2个Mapper
│   ├── service/        VesselService (航次/集港疏港批次/截关提醒)
│   └── controller/     VesselController
│
├── yard-equipment/                      # 设备调度模块
│   ├── scheduler/      TaskScheduler (优先级队列 + 设备分配)
│   ├── entity/         Equipment / EquipmentTask
│   ├── mapper/         2个Mapper
│   ├── service/        EquipmentService
│   └── controller/     EquipmentController
│
├── yard-billing/                        # 计费对账模块
│   ├── calc/           FeeCalculator (阶梯堆存费/装卸/搬移/吊箱)
│   ├── entity/         FeeRate / FeeTransaction / BillingInvoice
│   ├── mapper/         3个Mapper
│   ├── service/        BillingService (费率/费用生成/账单/对账/支付)
│   └── controller/     BillingController
│
└── yard-bootstrap/                      # 启动模块
    ├── YardApplication.java             Spring Boot 启动类
    ├── application.yml                  主配置
    └── resources/sql/
        ├── schema.sql                   全部建表脚本
        └── data.sql                     初始化测试数据
```

### 1.2 模块依赖关系

```
                ┌──────────────┐
                │ yard-common  │
                └──────┬───────┘
                       │ 依赖
       ┌───────────────┼───────────────┐
       │               │               │
┌──────┴──────┐ ┌──────┴──────┐ ┌──────┴──────┐
│yard-container│ │ yard-vessel │ │yard-equipment│
└──────┬──────┘ └─────────────┘ └─────────────┘
       │ 依赖
       ├─────────────────────────────────┐
       │                                 │
┌──────┴──────┐                   ┌──────┴──────┐
│  yard-gate  │                   │ yard-billing│
└─────────────┘                   └─────────────┘
       │                                 │
       └───────────────┬─────────────────┘
                       │
              ┌────────┴────────┐
              │   yard-yard     │
              └────────┬────────┘
                       │
              ┌────────┴────────┐
              │  yard-bootstrap │
              └─────────────────┘
```

---

## 二、核心设计说明

### 2.1 闸口验放状态机

#### 2.1.1 状态流转图

```
  PENDING(待验放)
      │ START_OCR
      ▼
  OCR_VERIFY(OCR识别中)
      │ OCR_PASSED            │ OCR_FAILED
      │                        └──► REJECTED(已拒绝)
      ├───────────WEIGHING(过磅中)
      │  OCR_PASSED_INSPECT
      ▼
  INSPECTING(查验中)
      │ INSPECT_PASSED          │ INSPECT_FAILED
      │                          └──► REJECTED
      ▼
  APPROVED(已放行)
      │ PASS_COMPLETE
      ▼
  COMPLETED(已完成)

  任何中间状态 ──CANCEL──► CANCELED(已取消)
  WEIGHING ──WEIGH_OVERLOAD──► REJECTED
```

#### 2.1.2 状态机核心代码

**位置**: [GatePassStateMachine.java](yard-gate/src/main/java/com/port/yard/gate/statemachine/GatePassStateMachine.java)

- 继承 `AbstractStateMachine<S,E>`，模板方法模式驱动
- 通过 `canTransit()` 预校验，`transition(event)` 执行流转
- 流转完成触发 `onStateChanged()` 钩子，可用于发通知/写日志

#### 2.1.3 幂等设计

**位置**: [Idempotent.java](yard-common/src/main/java/com/port/yard/common/annotation/Idempotent.java) + [IdempotentAspect.java](yard-common/src/main/java/com/port/yard/common/aspect/IdempotentAspect.java)

```
闸口验放幂等键 = 客户端生成的 idempotentKey
  │
  ▼
@Idempotent(bizType = "GATE_PASS_CREATE", key = "#dto.idempotentKey", expireTime = 120)
  │
  ├─1. 首次调用：Redisson RMapCache putIfAbsent 加锁 → 执行业务 → 缓存结果
  ├─2. 重复调用：putIfAbsent 命中 → 直接抛出 BusinessException(429)
  └─3. 异常情况：删除缓存key，允许下次重试
```

- **双重幂等保障**：注解层 Redisson 缓存 + 数据库层 `idempotent_key` 唯一索引
- **支持SpEL**：key 字段支持 Spring EL 从方法参数取值
- **超时自动释放**：默认120分钟后缓存过期，避免长时占用

#### 2.1.4 分布式锁

**位置**: [DistributedLock.java](yard-common/src/main/java/com/port/yard/common/annotation/DistributedLock.java) + [DistributedLockAspect.java](yard-common/src/main/java/com/port/yard/common/aspect/DistributedLockAspect.java)

```java
@DistributedLock(key = "#containerNo")   // 对同一箱加锁，避免并发占用/释放堆位
public boolean occupySlot(String containerNo, String slotCode, ...)
```

- Redisson 可重入锁实现，默认等待3秒、持有30秒
- 适用场景：堆位占用/释放、翻箱执行、设备任务分配

---

### 2.2 堆位分配算法 (打分制)

#### 2.2.1 区域预选规则

| 集装箱属性              | 目标区域类型   | 说明                               |
|-------------------------|---------------|------------------------------------|
| dangerousFlag = true    | DANGEROUS     | 危险品隔离区                        |
| temperature != null     | REEFER        | 冷藏箱区(带电源插座)                |
| loadStatus = LOADED     | HEAVY         | 重箱区                              |
| loadStatus = EMPTY      | EMPTY         | 空箱区                              |
| 以上均不匹配            | TEMP(后备)    | 临时堆放区，打分较低                |

#### 2.2.2 多维打分模型

**位置**: [SlotAllocator.java](yard-yard/src/main/java/com/port/yard/yard/algorithm/SlotAllocator.java)

```
总得分 = 基础分(100)
      + 区域类型匹配(+50 / 临时区+10 / 不匹配-30)
      + 箱型兼容(+30)
      + 配重分层(根据层数+重量动态 5~25)
         - 重箱>25吨 → 低层(1-2层)加分
         - 空箱 → 高层(4-5层)加分
      + 同航次集中(同一航次相邻堆位 +40)
      + 低层优先(Tier1 +30 / Tier2 +20 / 高层递减)
```

- 输出最优堆位 + TOP5备选方案，便于人工复核
- 约束条件：锁定堆位排除、占用排除、箱型限制、危险品许可、冷藏插座、承重上限

#### 2.2.3 翻箱调度 (被压箱识别)

```
目标箱位置：ZONE-A-012-03-2 (A区12贝 3排 2层)
  │
  ▼ findOverContainers(slotCode)
  ├─ 同贝位 + 同排 + 层数 > 2 → 被压
  ├─ 输出：ZONE-A-012-03-3 (箱A)
  │       ZONE-A-012-03-4 (箱B)
  │       ZONE-A-012-03-5 (箱C)
  └─ 按层号倒序生成搬移顺序：先搬 C → B → A
```

翻箱指令 `ShiftOrder` 自动记录 `overCount` 和 `overContainerNos`，关联设备调度模块生成搬移任务。

---

### 2.3 设备任务优先级调度

#### 2.3.1 优先级定义

| Level | 枚举            | 触发条件                       |
|-------|-----------------|--------------------------------|
| 1     | URGENT          | 截关时间<4小时、装船紧急       |
| 2     | HIGH            | 客户预约提箱(T-2小时内)        |
| 3     | NORMAL          | 常规进场、普通翻箱             |
| 4     | LOW             | 堆场整理、闲时翻箱归位         |

#### 2.3.2 调度流程

```
任务创建(PENDING)
    │ 按优先级+计划时间排序
    ▼
TaskScheduler.assignTask()
    │ 选择设备类型(RTG/STS/FL/ECH/REACH/TT)
    │ 优先 IDLE → 其次 WORKING(排队)
    ▼
任务下发(ASSIGNED) → 设备状态更新为 WORKING
    │
    ▼
执行中(RUNNING)
    │
    ▼
完成(COMPLETED) → 设备回归IDLE，累计工时更新
```

**位置**: [TaskScheduler.java](yard-equipment/src/main/java/com/port/yard/equipment/scheduler/TaskScheduler.java)

---

### 2.4 计费引擎 (阶梯费率)

#### 2.4.1 费率匹配顺序

```
查找 FeeRate：按 船公司 → 箱型 → 空重 → 通用默认 优先级匹配
    │
    ▼
费用计算：
  ├─ 堆存费 = Σ(阶梯天数 × 阶梯费率) × 箱型系数
  │   - 20GP = 1.0 / 40尺 = 1.5
  │   - 先扣免堆期 → 正常计费期 → 超期阶梯(step1→step2→step3)
  │
  ├─ 装卸费/吊箱费/搬移费 = 单价 × 作业次数 × 箱型系数
  │
  └─ 超期堆存费：超出免堆期部分按照阶梯费率加价
```

#### 2.4.2 典型堆存费费率表 (初始化数据)

| 费率代码      | 箱型 | 免堆期 | 6-10天 | 11-20天 | 21天+ |
|--------------|------|-------|-------|---------|-------|
| STOR-20-L    | 20GP | 5天   | 5元/天 | 8元/天  | 12元/天 |
| STOR-40-L    | 40GP | 5天   | 7.5元  | 12元    | 18元   |
| STOR-20-E    | 20空 | 7天   | 3元    | 5元     | 8元    |

**位置**: [FeeCalculator.java](yard-billing/src/main/java/com/port/yard/billing/calc/FeeCalculator.java)

---

## 三、核心业务流程

### 3.1 进场作业 (进场集港)

```
1. 集港预约 → POST /api/vessel/plan (生成集港批次)
2. 预约到闸 → POST /api/gate/appointment (提箱/集港预约)
3. 车辆到闸 → POST /api/gate/pass (创建验放单，幂等键防重)
   ├─ 事件: START_OCR → OCR_VERIFY (箱号OCR/车牌识别占位)
   ├─ 事件: OCR_PASSED → WEIGHING (自动过磅)
   ├─ 事件: WEIGH_DONE → APPROVED → 生成装卸费
4. 堆位分配 → POST /api/yard/allocate/{containerNo} (打分算法)
5. 设备任务 → POST /api/equipment/task (RTG落箱)
6. 占用堆位 → POST /api/yard/occupy (分布式锁)
7. 车辆离场 → 事件: PASS_COMPLETE → COMPLETED
   └─ 自动生成/更新 EIR电子交接单
```

### 3.2 出场作业 (提箱疏港)

```
1. 提箱预约 → POST /api/gate/appointment (出场预约必填)
2. 费用结算 → 生成堆存费 + 装卸费 → 支付确认
3. 生成账单 → POST /api/billing/invoice (账期开票)
4. 进场提箱 → POST /api/gate/pass (direction=OUT，校验预约)
   ├─ 翻箱检测 → findOverContainers → 生成翻箱指令
   ├─ 翻箱执行 → POST /api/yard/shift-order/{orderNo}/execute
   ├─ 释放堆位 → POST /api/yard/release
5. 闸口放行 → 事件: APPROVED → PASS_COMPLETE
   └─ EIR单填写出场信息，状态COMPLETED
```

### 3.3 船期衔接

```
进出场计划 t_vessel_plan
  ├─ 集港批次 BATCH-XXX：按截关时间倒排，分批进场
  ├─ 装船批次：按航次 + 贝位规划，生成装船序列
  └─ 疏港批次：卸船 → 闸口出场 → 陆路疏运
截关时间监控 → GET /api/vessel/voyages/upcoming-cutoffs?hours=48
  └─ 截关T-4小时内: 自动提升该航次所有箱的作业优先级
```

---

## 四、快速启动

### 4.1 环境准备

```
JDK 17+
Maven 3.8+
MySQL 8.0  (端口3306, user:root/root, create database container_yard)
Redis 6.0+ (端口6379, 用于幂等缓存和分布式锁)
```

### 4.2 初始化数据库

```bash
mysql -uroot -proot < yard-bootstrap/src/main/resources/sql/schema.sql
mysql -uroot -proot container_yard < yard-bootstrap/src/main/resources/sql/data.sql
```

> schema.sql 会自动建库建表；data.sql 预置了堆场区域、费率、设备、航次等测试数据。
> 注意：区域创建后会通过 `YardService.createZone()` 自动生成所有堆位。首次启动后请调用：
> ```
> 对每个区域 zoneCode (A~F) 调用一次 POST /api/yard/zone 即可。
> ```

### 4.3 启动项目

```bash
mvn clean install -DskipTests
cd yard-bootstrap
mvn spring-boot:run
```

服务启动后：
- **API基地址**: http://localhost:8080/yard
- **Knife4j文档**: http://localhost:8080/yard/doc.html

### 4.4 冒烟测试

```bash
# 1. 创建一个20尺重箱档案
curl -X POST /yard/api/container \
  -H "Content-Type: application/json" \
  -d '{"containerNo":"MSKU1234567","containerType":"20GP","loadStatus":"LOADED","shippingLineCode":"MAEU","dangerousFlag":false}'

# 2. 闸口进场验放 (带幂等键)
curl -X POST /yard/api/gate/pass \
  -H "Content-Type: application/json" \
  -d '{"idempotentKey":"test-0001","direction":"IN","gateNo":"GATE-01","laneNo":"LANE-01","containerNo":"MSKU1234567","containerType":"20GP","loadStatus":"LOADED","truckPlate":"沪A12345"}'

# 3. 依次驱动状态机
curl -X POST /yard/api/gate/pass/{passNo}/event/START_OCR
curl -X POST /yard/api/gate/pass/{passNo}/event/OCR_PASSED \
  -d '{"ocrContainerNo":"MSKU1234567","ocrTruckPlate":"沪A12345"}'
curl -X POST /yard/api/gate/pass/{passNo}/event/WEIGH_DONE \
  -d '{"grossWeight":24.56,"tareWeight":2.2,"cargoWeight":22.36}'
curl -X POST /yard/api/gate/pass/{passNo}/event/PASS_COMPLETE

# 4. 智能分配堆位
curl -X POST /yard/api/yard/allocate/MSKU1234567

# 5. 占用堆位 (实际落箱)
curl -X POST "/yard/api/yard/occupy?containerNo=MSKU1234567&slotCode=ZONE-A-..."

# 6. 计算堆存费 (6月后)
curl -X POST "/yard/api/billing/txn/storage/MSKU1234567?calcDate=2026-06-20"

# 7. 出场提箱预约
curl -X POST /yard/api/gate/appointment \
  -d '{"direction":"OUT","containerNo":"MSKU1234567","truckPlate":"沪B98765","appointmentTime":"2026-06-20T10:00:00"}'
```

---

## 五、数据库ER关系 (核心)

```
t_container (箱档案) 1──N t_container_track (动态)
      │
      │ 1──1 进场/出场
      │
      ├── t_gate_pass (验放单) N────1 t_gate_appointment (预约)
      │                                │
      │                                └── t_eir_document (EIR单)
      │
      ├── t_yard_slot (堆位) N────1 t_yard_zone (区域)
      │       │
      │       └──1 被翻箱──N t_shift_order (翻箱指令)
      │                          │
      │                          └── N:1 t_equipment_task (设备任务)
      │                                     N:1
      │                                t_equipment (设备)
      │
      ├── N:1 t_vessel_voyage (航次)
      │        │ 1:N
      │        └── t_vessel_plan (作业计划/集港批次)
      │
      └── 1:N t_fee_transaction (费用明细) N:1 t_billing_invoice (客户账单)
                N:1
           t_fee_rate (费率表)
```

---

## 六、技术栈

| 层次   | 技术选型                                       |
|--------|------------------------------------------------|
| 基础   | JDK 17 + Spring Boot 3.2.5                    |
| ORM    | MyBatis-Plus 3.5.5 + 自动填充 + 逻辑删除       |
| 数据库 | MySQL 8 + Druid 连接池                        |
| 缓存   | Redis + Redisson (幂等、分布式锁)              |
| API    | SpringDoc OpenAPI 3 + Knife4j                 |
| 工具   | Hutool、Lombok、EasyExcel (预留导入导出)       |
| 模式   | 状态机模式、策略/模板(费率/调度)、AOP切面(幂等) |

---

## 七、可扩展点

1. **OCR/车牌识别**：当前为占位字段，可对接真实算法服务(HTTP/gRPC)并异步回写状态
2. **地磅接口**：可对接硬件串口/MQTT，收到过磅数据后自动触发状态流转
3. **自动截关提醒**：`@Scheduled` 每30分扫描临近截关航次，推送告警并提升任务优先级
4. **夜间堆存费批处理**：每日01:00批量扫描在堆箱，自动生成 `FeeTransaction`
5. **Websocket实时看板**：闸口排队、设备位置、堆场热力图、作业统计
