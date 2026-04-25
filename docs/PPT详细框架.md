# AI 智能客服系统 — PPT 详细框架

**演讲时长**：5-8 分钟  
**页数**：8 页  
**推荐主题**：`corporate-clean`（企业正式风格）  
**布局模板来源**：html-ppt skill

---

## 整体文件结构

```
ai-consult-ppt/
├── index.html          # 主PPT文件
├── style.css           # 自定义样式（可选）
└── assets/             # 软链接到 html-ppt/assets/
```

---

## 第 1 页：封面

### 布局方案
使用 `cover.html` 布局模板

### HTML 结构

```html
<section class="slide" data-title="Cover">
  <div class="deck-header">
    <span class="eyebrow">项目交付汇报 · 2026</span>
    <span class="eyebrow">Ai-Consult</span>
  </div>
  <div class="anim-stagger-list">
    <p class="kicker">Enterprise Solution · 企业级智能客服</p>
    <h1 class="h1 anim-fade-up" data-anim="fade-up">
      AI 智能客服系统<br><span class="gradient-text">项目交付汇报</span>
    </h1>
    <p class="lede">基于大语言模型与 RAG 技术的企业级智能客服解决方案</p>
    <div class="row wrap mt-l">
      <span class="pill pill-accent">知识库自动化</span>
      <span class="pill">AI 问答引擎</span>
      <span class="pill">人机协同</span>
      <span class="pill">数据洞察</span>
    </div>
  </div>
  <div class="deck-footer">
    <span class="dim2">项目组 · 2026年4月</span>
    <span class="slide-number" data-current="1" data-total="8"></span>
  </div>
  <aside class="notes">
    <p>各位领导好，今天由我来汇报<strong>AI 智能客服系统</strong>的项目交付成果。</p>
    <p>这个项目是我们团队过去几个月的核心工作，目标是打造一套<strong>基于大语言模型</strong>的企业级智能客服解决方案。</p>
    <p>接下来我会从<strong>项目背景、技术架构、核心功能、交付成果</strong>四个方面来介绍。</p>
  </aside>
</section>
```

### 逐字稿

> 各位领导好，今天由我来汇报 **AI 智能客服系统** 的项目交付成果。
> 
> 这个项目是我们团队过去几个月的核心工作，目标是打造一套 **基于大语言模型** 的企业级智能客服解决方案。
> 
> 接下来我会从 **项目背景、技术架构、核心功能、交付成果** 四个方面来介绍。

---

## 第 2 页：项目背景与目标

### 布局方案
使用 `comparison.html` 布局模板（痛点 vs 目标）

### HTML 结构

```html
<section class="slide" data-title="Background">
  <p class="kicker">Why · 为什么需要智能客服</p>
  <h2 class="h2">传统客服的痛点与我们的目标</h2>
  <div class="vs">
    <div class="card bad-side side anim-fade-left" data-anim="fade-left">
      <h3>📉 传统客服痛点</h3>
      <ul>
        <li>人力成本高：7×24 小时值守，人员投入大</li>
        <li>响应效率低：高峰期排队等待，用户满意度下降</li>
        <li>知识管理散：产品信息分散，回复口径不一致</li>
        <li>数据利用弱：海量咨询数据未能有效分析</li>
      </ul>
    </div>
    <div class="mid">→</div>
    <div class="card good-side side anim-fade-right" data-anim="fade-right">
      <h3>📈 项目目标</h3>
      <ul>
        <li>知识库自动化构建，效率提升 <b>80%</b></li>
        <li>AI 问答准确率 <b>&gt;95%</b>，响应 &lt;5 秒</li>
        <li>人机协同无缝衔接，转接准确率 <b>&gt;98%</b></li>
        <li>数据驱动运营决策，全量日志分析</li>
      </ul>
    </div>
  </div>
  <aside class="notes">
    <p>先说<strong>为什么需要智能客服</strong>。传统客服有四个核心痛点。</p>
    <p>第一，<strong>人力成本高</strong>，要 7×24 小时值守，人员投入非常大。</p>
    <p>第二，<strong>响应效率低</strong>，高峰期用户排队等待，满意度直接下降。</p>
    <p>第三，<strong>知识管理散</strong>，产品信息分散在各个地方，客服回复口径不一致。</p>
    <p>第四，<strong>数据利用弱</strong>，海量的咨询数据没有有效分析和挖掘。</p>
    <p>所以我们的目标是：<strong>知识库自动化构建效率提升 80%</strong>，<strong>AI 问答准确率超过 95%</strong>，<strong>人机协同转接准确率超过 98%</strong>。</p>
  </aside>
</section>
```

### 自定义 CSS（添加到 style.css）

```css
.vs{display:grid;grid-template-columns:1fr 90px 1fr;gap:28px;align-items:stretch;margin-top:30px}
.vs .side{padding:30px}
.vs .mid{font-size:56px;font-weight:800;color:var(--text-3);display:flex;align-items:center;justify-content:center}
.vs .bad-side{border-top:3px solid var(--bad)}
.vs .good-side{border-top:3px solid var(--good)}
.vs h3{font-size:24px}
.vs ul{padding-left:20px;font-size:15px;line-height:1.8;color:var(--text-2)}
.vs li::marker{color:var(--bad)}
.vs .good-side li::marker{color:var(--good)}
```

### 逐字稿

> 先说 **为什么需要智能客服**。传统客服有四个核心痛点。
> 
> 第一，**人力成本高**，要 7×24 小时值守，人员投入非常大。
> 
> 第二，**响应效率低**，高峰期用户排队等待，满意度直接下降。
> 
> 第三，**知识管理散**，产品信息分散在各个地方，客服回复口径不一致。
> 
> 第四，**数据利用弱**，海量的咨询数据没有有效分析和挖掘。
> 
> 所以我们的目标是：**知识库自动化构建效率提升 80%**，**AI 问答准确率超过 95%**，**人机协同转接准确率超过 98%**。

---

## 第 3 页：系统架构

### 布局方案
使用 `arch-diagram.html` 布局模板（四层架构图）

### HTML 结构

```html
<section class="slide" data-title="Architecture">
  <p class="kicker">Architecture · 技术架构</p>
  <h2 class="h2">四层架构设计</h2>
  <div class="arch anim-stagger-list" data-anim-target>
    <div class="tier">
      <div class="tname">前端展示层</div>
      <div class="cells three">
        <div class="cell"><div class="ic">🖥️</div><h4>管理端</h4><p>Vue 3 + Element Plus</p></div>
        <div class="cell"><div class="ic">💬</div><h4>客户端</h4><p>Vue 3 + Pinia</p></div>
        <div class="cell"><div class="ic">📦</div><h4>聊天 SDK</h4><p>零依赖嵌入</p></div>
      </div>
    </div>
    <div class="tier hl">
      <div class="tname">后端服务层</div>
      <div class="cells four">
        <div class="cell"><div class="ic">☕</div><h4>Spring Boot 3.2</h4><p>核心框架</p></div>
        <div class="cell"><div class="ic">🔐</div><h4>Spring Security</h4><p>JWT 认证</p></div>
        <div class="cell"><div class="ic">🔌</div><h4>WebSocket</h4><p>实时通信</p></div>
        <div class="cell"><div class="ic">📡</div><h4>WebFlux</h4><p>流式输出</p></div>
      </div>
    </div>
    <div class="tier">
      <div class="tname">AI 编排层</div>
      <div class="cells three">
        <div class="cell"><div class="ic">🤖</div><h4>Dify 平台</h4><p>AI 编排核心</p></div>
        <div class="cell"><div class="ic">📚</div><h4>知识库</h4><p>RAG 检索增强</p></div>
        <div class="cell"><div class="ic">🔄</div><h4>Workflow</h4><p>对话流编排</p></div>
      </div>
    </div>
    <div class="tier">
      <div class="tname">数据存储层</div>
      <div class="cells two">
        <div class="cell"><div class="ic">🐘</div><h4>PostgreSQL 16</h4><p>关系型数据库</p></div>
        <div class="cell"><div class="ic">🧬</div><h4>pgvector</h4><p>向量检索引擎</p></div>
      </div>
    </div>
  </div>
  <aside class="notes">
    <p>接下来看<strong>技术架构</strong>。我们采用四层架构设计。</p>
    <p>最上层是<strong>前端展示层</strong>，包括管理端、客户端和一个独立的聊天 SDK。管理端给运营人员用，客户端给终端用户用，聊天 SDK 可以嵌入到任何网站。</p>
    <p>中间是<strong>后端服务层</strong>，基于 Spring Boot 3.2，用 Spring Security 做 JWT 认证，WebSocket 做实时通信，WebFlux 做流式输出。</p>
    <p>再往下是<strong>AI 编排层</strong>，我们选择 Dify 平台作为核心，负责知识库管理和 RAG 检索增强生成。</p>
    <p>最底层是<strong>数据存储层</strong>，PostgreSQL 16 配合 pgvector 扩展，支持向量相似度检索。</p>
  </aside>
</section>
```

### 自定义 CSS

```css
.arch{margin-top:20px;display:grid;grid-template-rows:auto auto auto auto;gap:18px}
.arch .tier{display:grid;grid-template-columns:120px 1fr;align-items:stretch;gap:22px}
.arch .tname{display:flex;align-items:center;justify-content:center;background:var(--surface-2);border-radius:var(--radius);padding:18px;font-weight:600;font-size:13px;color:var(--text-2);text-transform:uppercase;letter-spacing:.1em;text-align:center}
.arch .cells{display:grid;grid-template-columns:repeat(4,1fr);gap:14px}
.arch .cells.three{grid-template-columns:repeat(3,1fr)}
.arch .cells.two{grid-template-columns:repeat(2,1fr)}
.arch .cell{background:var(--surface);border:1px solid var(--border);border-radius:var(--radius);padding:16px;text-align:center;box-shadow:var(--shadow)}
.arch .cell .ic{font-size:24px}
.arch .cell h4{font-size:14px;margin:6px 0 2px}
.arch .cell p{font-size:11px;color:var(--text-3);margin:0}
.arch .tier.hl .cell{border-top:3px solid var(--accent)}
```

### 逐字稿

> 接下来看 **技术架构**。我们采用四层架构设计。
> 
> 最上层是 **前端展示层**，包括管理端、客户端和一个独立的聊天 SDK。管理端给运营人员用，客户端给终端用户用，聊天 SDK 可以嵌入到任何网站。
> 
> 中间是 **后端服务层**，基于 Spring Boot 3.2，用 Spring Security 做 JWT 认证，WebSocket 做实时通信，WebFlux 做流式输出。
> 
> 再往下是 **AI 编排层**，我们选择 Dify 平台作为核心，负责知识库管理和 RAG 检索增强生成。
> 
> 最底层是 **数据存储层**，PostgreSQL 16 配合 pgvector 扩展，支持向量相似度检索。

---

## 第 4 页：核心功能

### 布局方案
使用 `bullets.html` 布局模板（四大核心能力）

### HTML 结构

```html
<section class="slide" data-title="Features">
  <p class="kicker">Features · 核心功能</p>
  <h2 class="h2">四大核心能力</h2>
  <p class="lede mb-l">覆盖智能客服全链路业务场景</p>
  <ul class="grid g2 anim-stagger-list" style="list-style:none;padding:0;margin:0;gap:18px" data-anim-target>
    <li class="card card-accent">
      <h4>📚 知识库管理</h4>
      <p class="dim">支持 PDF/Excel/Word 多格式文档上传，自动解析、分段、向量化索引，一键同步至 Dify 知识库。</p>
    </li>
    <li class="card card-accent">
      <h4>🤖 AI 智能问答</h4>
      <p class="dim">基于 RAG 的精准问答，支持流式输出、多轮对话、权限分级，回答附带知识库引用来源。</p>
    </li>
    <li class="card card-accent">
      <h4>👨‍💼 人工客服</h4>
      <p class="dim">一键转人工，自动打包上下文，WebSocket 实时通信，支持客服状态管理与负载均衡转接。</p>
    </li>
    <li class="card card-accent">
      <h4>📊 数据洞察</h4>
      <p class="dim">全量咨询日志记录，问题自动分类（18 个预设分类），相似问题聚类，多维度统计分析。</p>
    </li>
  </ul>
  <aside class="notes">
    <p>系统的<strong>四大核心功能</strong>，覆盖智能客服的全链路业务场景。</p>
    <p>第一是<strong>知识库管理</strong>。支持 PDF、Excel、Word 多格式文档上传，自动完成解析、分段、向量化索引，然后一键同步到 Dify 知识库。</p>
    <p>第二是<strong>AI 智能问答</strong>。基于 RAG 技术实现精准问答，支持流式输出、多轮对话，还能根据用户登录状态做权限分级，回答会附带知识库的引用来源。</p>
    <p>第三是<strong>人工客服</strong>。用户可以一键转人工，系统会自动打包上下文信息，通过 WebSocket 实现实时通信，还支持客服状态管理和负载均衡转接。</p>
    <p>第四是<strong>数据洞察</strong>。全量记录咨询日志，问题会自动分类到 18 个预设分类，相似问题会聚类，方便运营做数据分析。</p>
  </aside>
</section>
```

### 逐字稿

> 系统的 **四大核心功能**，覆盖智能客服的全链路业务场景。
> 
> 第一是 **知识库管理**。支持 PDF、Excel、Word 多格式文档上传，自动完成解析、分段、向量化索引，然后一键同步到 Dify 知识库。
> 
> 第二是 **AI 智能问答**。基于 RAG 技术实现精准问答，支持流式输出、多轮对话，还能根据用户登录状态做权限分级，回答会附带知识库的引用来源。
> 
> 第三是 **人工客服**。用户可以一键转人工，系统会自动打包上下文信息，通过 WebSocket 实现实时通信，还支持客服状态管理和负载均衡转接。
> 
> 第四是 **数据洞察**。全量记录咨询日志，问题会自动分类到 18 个预设分类，相似问题会聚类，方便运营做数据分析。

---

## 第 5 页：项目成果

### 布局方案
使用 `kpi-grid.html` 布局模板（四个关键数字）

### HTML 结构

```html
<section class="slide" data-title="Deliverables">
  <p class="kicker">Deliverables · 交付成果</p>
  <h2 class="h2">项目交付一览</h2>
  <div class="grid g4 mt-l anim-stagger-list" data-anim-target>
    <div class="card">
      <p class="eyebrow">后端服务</p>
      <div style="font-size:48px;font-weight:800"><span class="counter" data-to="22">0</span> 个</div>
      <p class="dim">Controller + 39 个 Service</p>
    </div>
    <div class="card">
      <p class="eyebrow">前端页面</p>
      <div style="font-size:48px;font-weight:800"><span class="counter" data-to="22">0</span> 页</div>
      <p class="dim">管理端 12 页 + 客户端 10 页</p>
    </div>
    <div class="card">
      <p class="eyebrow">API 接口</p>
      <div style="font-size:48px;font-weight:800"><span class="counter" data-to="18">0</span> 组</div>
      <p class="dim">完整 RESTful 接口</p>
    </div>
    <div class="card">
      <p class="eyebrow">独立 SDK</p>
      <div style="font-size:48px;font-weight:800"><span class="counter" data-to="1">0</span> 个</div>
      <p class="dim">零依赖嵌入组件</p>
    </div>
  </div>
  <aside class="notes">
    <p>来看<strong>项目交付成果</strong>。</p>
    <p>后端服务方面，我们开发了<strong>22 个 Controller</strong> 和 <strong>39 个 Service</strong>，覆盖用户管理、聊天、知识库、客服等所有业务模块。</p>
    <p>前端页面方面，管理端有 <strong>12 个页面</strong>，客户端有 <strong>10 个页面</strong>，总共 22 个页面。</p>
    <p>API 接口方面，我们设计了 <strong>18 个 API 分组</strong>，提供完整的 RESTful 接口，支持所有业务场景。</p>
    <p>另外还有一个<strong>独立的聊天 SDK</strong>，零依赖，可以嵌入到任何网站使用。</p>
  </aside>
</section>
```

### 逐字稿

> 来看 **项目交付成果**。
> 
> 后端服务方面，我们开发了 **22 个 Controller** 和 **39 个 Service**，覆盖用户管理、聊天、知识库、客服等所有业务模块。
> 
> 前端页面方面，管理端有 **12 个页面**，客户端有 **10 个页面**，总共 22 个页面。
> 
> API 接口方面，我们设计了 **18 个 API 分组**，提供完整的 RESTful 接口，支持所有业务场景。
> 
> 另外还有一个 **独立的聊天 SDK**，零依赖，可以嵌入到任何网站使用。

---

## 第 6 页：质量与安全

### 布局方案
使用 `two-column.html` 布局模板（质量 + 安全双栏）

### HTML 结构

```html
<section class="slide" data-title="Quality">
  <p class="kicker">Quality · 质量保障</p>
  <h2 class="h2">质量保障与安全设计</h2>
  <div class="grid g2 mt-l" style="gap:28px">
    <div class="card" style="padding:28px">
      <h3 style="margin-bottom:16px">🧪 质量保障</h3>
      <ul style="padding-left:20px;font-size:15px;line-height:2;color:var(--text-2)">
        <li><strong>测试覆盖</strong>：单元测试 + 集成测试，覆盖核心模块</li>
        <li><strong>代码质量</strong>：Controller-Service-Repository 三层架构</li>
        <li><strong>统一响应</strong>：ApiResponse 包装所有接口响应</li>
        <li><strong>异常处理</strong>：GlobalExceptionHandler 全局捕获</li>
      </ul>
    </div>
    <div class="card" style="padding:28px">
      <h3 style="margin-bottom:16px">🔐 安全设计</h3>
      <ul style="padding-left:20px;font-size:15px;line-height:2;color:var(--text-2)">
        <li><strong>认证机制</strong>：JWT 令牌认证，2 小时有效期</li>
        <li><strong>权限控制</strong>：RBAC 模型（ADMIN/AGENT/USER）</li>
        <li><strong>密码加密</strong>：BCrypt 哈希算法</li>
        <li><strong>API 保护</strong>：Key 后端管理，不暴露前端</li>
      </ul>
    </div>
  </div>
  <aside class="notes">
    <p>在<strong>质量保障</strong>方面，我们做了四件事。</p>
    <p>第一，<strong>测试覆盖</strong>，单元测试和集成测试覆盖了聊天、客服、知识库等核心模块。</p>
    <p>第二，<strong>代码质量</strong>，严格遵循 Controller-Service-Repository 三层架构。</p>
    <p>第三，<strong>统一响应格式</strong>，所有接口都用 ApiResponse 包装，格式一致。</p>
    <p>第四，<strong>全局异常处理</strong>，用 GlobalExceptionHandler 统一捕获和处理异常。</p>
    <p>在<strong>安全设计</strong>方面，我们用 JWT 做认证，采用 RBAC 权限模型，密码用 BCrypt 加密，所有 API Key 都在后端管理，不会暴露到前端。</p>
  </aside>
</section>
```

### 逐字稿

> 在 **质量保障** 方面，我们做了四件事。
> 
> 第一，**测试覆盖**，单元测试和集成测试覆盖了聊天、客服、知识库等核心模块。
> 
> 第二，**代码质量**，严格遵循 Controller-Service-Repository 三层架构。
> 
> 第三，**统一响应格式**，所有接口都用 ApiResponse 包装，格式一致。
> 
> 第四，**全局异常处理**，用 GlobalExceptionHandler 统一捕获和处理异常。
> 
> 在 **安全设计** 方面，我们用 JWT 做认证，采用 RBAC 权限模型，密码用 BCrypt 加密，所有 API Key 都在后端管理，不会暴露到前端。

---

## 第 7 页：后续规划

### 布局方案
使用 `roadmap.html` 布局模板（四阶段规划）

### HTML 结构

```html
<section class="slide" data-title="Roadmap">
  <p class="kicker">Roadmap · 后续规划</p>
  <h2 class="h2">未来优化方向</h2>
  <div class="rm">
    <div class="col now">
      <span class="tag">PHASE 1</span>
      <h4>渠道扩展</h4>
      <ul>
        <li>微信公众号接入</li>
        <li>钉钉机器人</li>
        <li>企业微信</li>
      </ul>
    </div>
    <div class="col">
      <span class="tag">PHASE 2</span>
      <h4>性能优化</h4>
      <ul>
        <li>Redis 缓存</li>
        <li>数据库读写分离</li>
        <li>接口响应压缩</li>
      </ul>
    </div>
    <div class="col">
      <span class="tag">PHASE 3</span>
      <h4>容器部署</h4>
      <ul>
        <li>Docker Compose</li>
        <li>一键部署</li>
        <li>弹性伸缩</li>
      </ul>
    </div>
    <div class="col">
      <span class="tag">VISION</span>
      <h4>智能推荐</h4>
      <ul>
        <li>用户行为分析</li>
        <li>主动服务推送</li>
        <li>话术模板生成</li>
      </ul>
    </div>
  </div>
  <aside class="notes">
    <p>最后是<strong>后续规划</strong>，我们分四个阶段来推进。</p>
    <p><strong>第一阶段是渠道扩展</strong>，计划接入微信公众号、钉钉机器人、企业微信，实现多渠道统一接入。</p>
    <p><strong>第二阶段是性能优化</strong>，引入 Redis 缓存，做数据库读写分离，对接口响应做压缩。</p>
    <p><strong>第三阶段是容器部署</strong>，完成 Docker Compose 编排，实现一键部署和弹性伸缩。</p>
    <p><strong>长远愿景是智能推荐</strong>，基于用户行为做分析，实现主动服务推送，还能自动生成客服话术模板。</p>
  </aside>
</section>
```

### 自定义 CSS

```css
.rm{display:grid;grid-template-columns:repeat(4,1fr);gap:0;margin-top:28px;border:1px solid var(--border);border-radius:var(--radius);overflow:hidden}
.rm .col{padding:20px 22px;border-right:1px solid var(--border);background:var(--surface);position:relative}
.rm .col:last-child{border-right:none}
.rm .col .tag{display:inline-block;padding:3px 12px;border-radius:999px;font-size:11px;background:var(--surface-2);color:var(--text-2);margin-bottom:10px}
.rm .col.now{background:color-mix(in srgb,var(--accent) 6%,var(--surface))}
.rm .col.now .tag{background:var(--accent);color:#fff}
.rm h4{font-size:15px;margin:8px 0 4px}
.rm ul{padding-left:18px;margin:8px 0 0;font-size:13px;color:var(--text-2)}
.rm li{margin-bottom:6px;line-height:1.5}
```

### 逐字稿

> 最后是 **后续规划**，我们分四个阶段来推进。
> 
> **第一阶段是渠道扩展**，计划接入微信公众号、钉钉机器人、企业微信，实现多渠道统一接入。
> 
> **第二阶段是性能优化**，引入 Redis 缓存，做数据库读写分离，对接口响应做压缩。
> 
> **第三阶段是容器部署**，完成 Docker Compose 编排，实现一键部署和弹性伸缩。
> 
> **长远愿景是智能推荐**，基于用户行为做分析，实现主动服务推送，还能自动生成客服话术模板。

---

## 第 8 页：致谢

### 布局方案
使用 `thanks.html` 布局模板

### HTML 结构

```html
<section class="slide center tc" data-title="Thanks">
  <div>
    <div class="anim-confetti-burst" style="display:inline-block;padding:40px"></div>
    <h1 class="h1 anim-fade-up" data-anim="fade-up" style="font-size:140px;line-height:1">
      <span class="gradient-text">感谢聆听</span>
    </h1>
    <p class="lede" style="margin:18px auto 0;max-width:600px">
      项目已完成全部核心功能开发与测试，系统已具备生产环境部署条件
    </p>
    <div class="row mt-l" style="justify-content:center;gap:32px">
      <div class="dim"><b>AI 智能客服系统</b> · 项目组</div>
      <div class="dim">2026年4月</div>
    </div>
  </div>
  <aside class="notes">
    <p><strong>感谢各位领导的聆听</strong>。</p>
    <p>目前项目已经完成了<strong>全部核心功能的开发和测试</strong>，系统已经具备生产环境部署的条件。</p>
    <p>后续我们会继续推进渠道扩展和性能优化工作。</p>
    <p><strong>欢迎各位提问和交流</strong>，谢谢！</p>
  </aside>
</section>
```

### 逐字稿

> **感谢各位领导的聆听**。
> 
> 目前项目已经完成了 **全部核心功能的开发和测试**，系统已经具备生产环境部署的条件。
> 
> 后续我们会继续推进渠道扩展和性能优化工作。
> 
> **欢迎各位提问和交流**，谢谢！

---

## 完整 HTML 文件模板

### index.html 完整结构

```html
<!DOCTYPE html>
<html lang="zh-CN" data-themes="corporate-clean,tokyo-night,dracula">
<head>
  <meta charset="utf-8">
  <title>AI 智能客服系统 — 项目交付汇报</title>
  <link rel="stylesheet" href="../../../assets/fonts.css">
  <link rel="stylesheet" href="../../../assets/base.css">
  <link rel="stylesheet" id="theme-link" href="../../../assets/themes/corporate-clean.css">
  <link rel="stylesheet" href="../../../assets/animations/animations.css">
  <link rel="stylesheet" href="style.css">
</head>
<body>
<div class="deck">

  <!-- 第 1 页：封面 -->
  <section class="slide" data-title="Cover">
    <!-- ... 见上文 ... -->
  </section>

  <!-- 第 2 页：项目背景与目标 -->
  <section class="slide" data-title="Background">
    <!-- ... 见上文 ... -->
  </section>

  <!-- 第 3 页：系统架构 -->
  <section class="slide" data-title="Architecture">
    <!-- ... 见上文 ... -->
  </section>

  <!-- 第 4 页：核心功能 -->
  <section class="slide" data-title="Features">
    <!-- ... 见上文 ... -->
  </section>

  <!-- 第 5 页：项目成果 -->
  <section class="slide" data-title="Deliverables">
    <!-- ... 见上文 ... -->
  </section>

  <!-- 第 6 页：质量与安全 -->
  <section class="slide" data-title="Quality">
    <!-- ... 见上文 ... -->
  </section>

  <!-- 第 7 页：后续规划 -->
  <section class="slide" data-title="Roadmap">
    <!-- ... 见上文 ... -->
  </section>

  <!-- 第 8 页：致谢 -->
  <section class="slide center tc" data-title="Thanks">
    <!-- ... 见上文 ... -->
  </section>

</div>
<script src="../../../assets/runtime.js"></script>
</body>
</html>
```

---

## style.css 完整内容

```css
/* 对比布局 */
.vs{display:grid;grid-template-columns:1fr 90px 1fr;gap:28px;align-items:stretch;margin-top:30px}
.vs .side{padding:30px}
.vs .mid{font-size:56px;font-weight:800;color:var(--text-3);display:flex;align-items:center;justify-content:center}
.vs .bad-side{border-top:3px solid var(--bad)}
.vs .good-side{border-top:3px solid var(--good)}
.vs h3{font-size:24px}
.vs ul{padding-left:20px;font-size:15px;line-height:1.8;color:var(--text-2)}
.vs li::marker{color:var(--bad)}
.vs .good-side li::marker{color:var(--good)}

/* 架构图布局 */
.arch{margin-top:20px;display:grid;grid-template-rows:auto auto auto auto;gap:18px}
.arch .tier{display:grid;grid-template-columns:120px 1fr;align-items:stretch;gap:22px}
.arch .tname{display:flex;align-items:center;justify-content:center;background:var(--surface-2);border-radius:var(--radius);padding:18px;font-weight:600;font-size:13px;color:var(--text-2);text-transform:uppercase;letter-spacing:.1em;text-align:center}
.arch .cells{display:grid;grid-template-columns:repeat(4,1fr);gap:14px}
.arch .cells.three{grid-template-columns:repeat(3,1fr)}
.arch .cells.two{grid-template-columns:repeat(2,1fr)}
.arch .cell{background:var(--surface);border:1px solid var(--border);border-radius:var(--radius);padding:16px;text-align:center;box-shadow:var(--shadow)}
.arch .cell .ic{font-size:24px}
.arch .cell h4{font-size:14px;margin:6px 0 2px}
.arch .cell p{font-size:11px;color:var(--text-3);margin:0}
.arch .tier.hl .cell{border-top:3px solid var(--accent)}

/* Roadmap 布局 */
.rm{display:grid;grid-template-columns:repeat(4,1fr);gap:0;margin-top:28px;border:1px solid var(--border);border-radius:var(--radius);overflow:hidden}
.rm .col{padding:20px 22px;border-right:1px solid var(--border);background:var(--surface);position:relative}
.rm .col:last-child{border-right:none}
.rm .col .tag{display:inline-block;padding:3px 12px;border-radius:999px;font-size:11px;background:var(--surface-2);color:var(--text-2);margin-bottom:10px}
.rm .col.now{background:color-mix(in srgb,var(--accent) 6%,var(--surface))}
.rm .col.now .tag{background:var(--accent);color:#fff}
.rm h4{font-size:15px;margin:8px 0 4px}
.rm ul{padding-left:18px;margin:8px 0 0;font-size:13px;color:var(--text-2)}
.rm li{margin-bottom:6px;line-height:1.5}
```

---

## 键盘快捷键

| 键 | 动作 |
|---|---|
| `←` `→` | 翻页 |
| `S` | 打开演讲者窗口（显示逐字稿） |
| `T` | 切换主题 |
| `F` | 全屏 |
| `O` | 总览 |

---

## 使用说明

1. 将上述 HTML 结构复制到 `index.html` 文件
2. 将 CSS 内容复制到 `style.css` 文件
3. 确保 `assets/` 目录正确链接到 html-ppt 的 assets
4. 用浏览器打开 `index.html`
5. 按 `S` 键打开演讲者窗口查看逐字稿
6. 按 `T` 键切换主题风格
