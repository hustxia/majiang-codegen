import Layout from '@/layout/index.vue'
import { getRouters } from '@/api/user'

/**
 * 动态路由（V2.0）
 *
 * 后端 /auth/routers 只下发"菜单长什么样"（path / component 字符串 / 标题 / 图标），
 * 这里负责把 component 字符串解析成真正的异步组件，并组装成 vue-router 能吃的结构。
 * 这样后端加一张表、注册一个菜单，前端不用改代码也不用重新打包。
 */

// V9.5「AI 建表推荐」静态入口：不依赖后端菜单表，前端注入即可在侧边栏出现并可达。
// 仅新增菜单节点，不改动任何 V9.4 路由/页面（AC-01）。
const V95_AIBUILD_MENU = {
  id: 'v95_aibuild',
  title: 'V9.5 AI 建表',
  icon: 'Tools',
  type: 2,
  path: '/gen/aibuild',
  component: 'gen/aibuild/index',
  children: []
}

// 模板影响面预览静态入口：与 V9.5 同理，不依赖后端菜单表即可在侧边栏出现并可达。
// 正式环境若需权限管控，在 sys_menu 补 path=/gen/template-impact、component=gen/templateImpact 的记录即可。
const TEMPLATE_IMPACT_MENU = {
  id: 'gen_template_impact',
  title: '模板影响面',
  icon: 'Document',
  type: 2,
  path: '/gen/template-impact',
  component: 'gen/templateImpact',
  children: []
}

// V9.19 模板市场静态入口：预置/用户包列表、导入导出、删除用户包。
// 与上面两个入口同理，只追加菜单节点，不改动既有路由与页面。
const TEMPLATE_MARKET_MENU = {
  id: 'gen_template_market',
  title: '模板市场',
  icon: 'ShoppingCart',
  type: 2,
  path: '/gen/template-market',
  component: 'gen/templateMarket',
  children: []
}

// V9.21 SDD 规格工件链 + Converge 对账静态入口：工件版本化（五类）+ 规格对账报告。
// 与上面入口同理，只追加菜单节点；正式权限走 sys_menu（path=/gen/spec、/gen/converge）。
const SPEC_MENU = {
  id: 'gen_spec',
  title: '规格工件链',
  icon: 'EditPen',
  type: 2,
  path: '/gen/spec',
  component: 'gen/spec/index',
  children: []
}

// V10.3 Spec-First 工作台：工件放行看板 + 人为卡点静态入口。
const SPEC_GATE_MENU = {
  id: 'gen_spec_gate',
  title: 'Spec-First 工作台',
  icon: 'DocumentChecked',
  type: 2,
  path: '/gen/spec/gate',
  component: 'gen/spec/gate',
  children: []
}

const CONVERGE_MENU = {
  id: 'gen_converge',
  title: '规格对账',
  icon: 'Monitor',
  type: 2,
  path: '/gen/converge',
  component: 'gen/converge/index',
  children: []
}

// V9.22 行业范式市场：四包清单 + 安装向导 + 我的安装（静态入口，正式权限走 sys_menu）
const INDUSTRY_PACK_MENU = {
  id: 'gen_industry_pack',
  title: '行业范式市场',
  icon: 'ShoppingCart',
  type: 2,
  path: '/gen/industry-pack',
  component: 'gen/industryPack/index',
  children: []
}
const INDUSTRY_INSTALL_MENU = {
  id: 'gen_industry_install',
  title: '范式安装',
  icon: 'Plus',
  type: 2,
  path: '/gen/industry-pack/install',
  component: 'gen/industryPack/install',
  children: []
}
const INDUSTRY_INSTALLED_MENU = {
  id: 'gen_industry_installed',
  title: '我的范式安装',
  icon: 'List',
  type: 2,
  path: '/gen/industry-pack/installed',
  component: 'gen/industryPack/installed',
  children: []
}

// V9.25 M2.1 护栏澄清向导：一次一问 + 28 条行业规则（静态入口，正式权限走 sys_menu）。
const CLARIFY_MENU = {
  id: 'gen_clarify',
  title: '澄清向导',
  icon: 'Edit',
  type: 2,
  path: '/gen/clarify',
  component: 'gen/clarify/index',
  children: []
}

const GUARDRAIL_MENU = {
  id: 'gen_guardrail',
  title: '护栏规则',
  icon: 'Lock',
  type: 2,
  path: '/gen/guardrail',
  component: 'gen/guardrail/index',
  children: []
}

// V9.28 M2.3 后处理引擎：枚举/关联候选识别 + 三处同步 + 命中度仪表盘（静态入口，正式权限走 sys_menu）。
const POLISH_MENU = {
  id: 'gen_polish',
  title: '后处理引擎',
  icon: 'Connection',
  type: 2,
  path: '/gen/polish',
  component: 'gen/polish/index',
  children: []
}

// V9.29 M2.4 验收巡检看板：逐页巡检 + 空表格 + 视觉回归 + 验收签名（静态入口，正式权限走 sys_menu）。
const INSPECT_MENU = {
  id: 'gen_inspect',
  title: '截图验收',
  icon: 'Camera',
  type: 2,
  path: '/gen/inspect',
  component: 'gen/inspect/index',
  children: []
}

// V9.30 W13 集成发布全链路联调：门禁→巡检→签名三卡点交付链（静态入口，正式权限走 sys_menu）。
const RELEASE_MENU = {
  id: 'gen_release',
  title: '集成发布',
  icon: 'Finished',
  type: 2,
  path: '/gen/release',
  component: 'gen/release/index',
  children: []
}

// V7.30 M3.1 跨会话生成记忆：三层记忆 + 自动捕获 + 向量召回（静态入口，正式权限走 sys_menu）。
const MEMORY_MENU = {
  id: 'gen_memory',
  title: '项目记忆',
  icon: 'Collection',
  type: 2,
  path: '/gen/memory',
  component: 'gen/memory/index',
  children: []
}

// V9.33 数据批量操作能力包：批量增改删 + CSV 导入 + 分片并发（静态入口，正式权限走 sys_menu）。
const BATCH_MENU = {
  id: 'gen_batch',
  title: '批量操作',
  icon: 'Operation',
  type: 2,
  path: '/gen/batch',
  component: 'gen/batch/index',
  children: []
}

// V7.30 M3.2 本地模型路由与降本：敏感强制本地 + 离线降级 + 成本核算（静态入口，正式权限走 sys_menu）。
const MODEL_ROUTE_MENU = {
  id: 'gen_model_route',
  title: '模型路由',
  icon: 'Connection',
  type: 2,
  path: '/gen/model-route',
  component: 'gen/model-route/index',
  children: []
}

// V7.30 M3.3 AI 生成工作台：全流程编排 + 3 人工卡点 + 团队协作 + Dashboard（V9.35 静态入口，正式权限走 sys_menu）。
const WORKBENCH_MENU = {
  id: 'gen_workbench',
  title: '生成工作台',
  icon: 'Monitor',
  type: 2,
  path: '/gen/workbench',
  component: 'gen/workbench/index',
  children: []
}

// V9.23 MCP Server：连接配置、工具目录与调用审计静态入口。
const MCP_MENU = {
  id: 'gen_mcp',
  title: 'MCP Server',
  icon: 'monitor',
  type: 2,
  path: '/gen/mcp',
  component: 'gen/mcp/index',
  children: []
}

// V10.1 技能分发：SKILL.md 技能包列示、预览与扫描同步静态入口。
const SKILL_MENU = {
  id: 'gen_skill',
  title: '技能分发',
  icon: 'Document',
  type: 2,
  path: '/gen/skill',
  component: 'gen/skill/index',
  children: []
}

// V10.2 MCP 权限治理：工具分级 / 白名单 / 高危确认闭环静态入口。
const MCP_GOVERNANCE_MENU = {
  id: 'gen_mcp_governance',
  title: 'MCP 权限治理',
  icon: 'Lock',
  type: 2,
  path: '/gen/mcp/governance',
  component: 'gen/mcp/governance',
  children: []
}

// V10.4 生成物审查左移：行级审查注释 + 误报推翻反馈 + 置信度阈值回填静态入口。
const REVIEW_MENU = {
  id: 'gen_review',
  title: '生成物审查',
  icon: 'Stamp',
  type: 2,
  path: '/gen/review',
  component: 'gen/review/index',
  children: []
}

// V10.5 隔离式多 Agent 编排：4 Writer 独立 worktree + 主流程单点收口 + 零 diff 验证静态入口。
const AGENT_WORKTREE_MENU = {
  id: 'gen_agent_worktree',
  title: '多 Agent 编排',
  icon: 'Cpu',
  type: 2,
  path: '/gen/agent/worktree',
  component: 'gen/agent/worktree',
  children: []
}

// V10.6 可治理记忆层：白名单 fail-closed + 凭据拦截 + 物理清理验证 + 审计台账（静态入口）。
const MEMORY_GOVERNANCE_MENU = {
  id: 'gen_memory_governance',
  title: '记忆治理',
  icon: 'Lock',
  type: 2,
  path: '/gen/memory/governance',
  component: 'gen/memory/governance',
  children: []
}

// V10.7 上下文工程：token 瘦身（压缩保契约）+ 最新规范低 token 热注入（静态入口）。
const CONTEXT_ENGINEERING_MENU = {
  id: 'gen_context_engineering',
  title: '上下文工程',
  icon: 'MagicStick',
  type: 2,
  path: '/gen/context/engineering',
  component: 'gen/context/engineering',
  children: []
}

// V10.8 云边分层推理路由：敏感走本地 / 复杂走云 / 离线可用 / 决策可观测（静态入口）。
const INFER_ROUTE_MENU = {
  id: 'gen_infer_route',
  title: '推理路由',
  icon: 'Sort',
  type: 2,
  path: '/gen/infer/route',
  component: 'gen/infer/route',
  children: []
}

// V10.9 视觉交付流水线：关键帧 + 回归签名 + 可复现（静态入口）。
const VISUAL_DELIVERY_MENU = {
  id: 'gen_visual_delivery',
  title: '视觉交付',
  icon: 'VideoCamera',
  type: 2,
  path: '/gen/visual/delivery',
  component: 'gen/visual/delivery',
  children: []
}

// V10.10 供应链安全：SBOM + 依赖/密钥门禁 + 误报回填（静态入口）。
const SUPPLY_SECURITY_MENU = {
  id: 'gen_supply_security',
  title: '供应链安全',
  icon: 'Lock',
  type: 2,
  path: '/gen/supply/security',
  component: 'gen/supply/security',
  children: []
}

/**
 * V9.26 按功能域重组：后端下发的 /gen 子项 + 11 个静态入口统一归类。
 * 目录全部为 type=1（Layout 包裹），叶子沿用绝对路径，component 解析逻辑不变。
 */
const FUNCTION_GROUPS = [
  { id: 'fg_project', title: '项目与数据', icon: 'FolderOpened', path: '/gen-project',
    order: ['/gen/project', '/gen/table', '/gen/i18n', '/gen/api-catalog', '/gen/mcp', '/gen/mcp/governance'] },
  { id: 'fg_spec', title: '规格与质量', icon: 'DocumentChecked', path: '/gen-spec',
    order: ['/gen/clarify', '/gen/guardrail', '/gen/spec', '/gen/spec/gate', '/gen/review', '/gen/agent/worktree', '/gen/context/engineering', '/gen/polish', '/gen/inspect', '/gen/release', '/gen/memory', '/gen/memory/governance', '/gen/model-route', '/gen/infer/route', '/gen/supply/security', '/gen/batch', '/gen/converge', '/gen/workbench'] },
  { id: 'fg_template', title: '模板与范式', icon: 'Files', path: '/gen-template',
    order: ['/gen/template', '/gen/template-market', '/gen/template-impact', '/gen/skill', '@industry'] },
  { id: 'fg_build', title: '生成作业', icon: 'SetUp', path: '/gen-build',
    order: ['/gen/pipeline', '/gen/aibuild', '/gen/wizard', '/gen/output', '/gen/visual/delivery'] }
]

// 展示名覆盖：消除 /gen/project 与 /system 重名、去版本号前缀、统一中文
const TITLE_OVERRIDES = {
  '/gen/project': '项目管理',
  '/gen/table': '数据表管理',
  '/gen/aibuild': 'AI 智能建表',
  '/gen/mcp': 'MCP 服务',
  '/gen/mcp/governance': 'MCP 权限治理',
  '/gen/industry-pack': '范式市场'
}

const STATIC_MENUS = [
  V95_AIBUILD_MENU, TEMPLATE_IMPACT_MENU, TEMPLATE_MARKET_MENU, SPEC_MENU, SPEC_GATE_MENU, REVIEW_MENU, AGENT_WORKTREE_MENU, CONTEXT_ENGINEERING_MENU, CONVERGE_MENU,
  INDUSTRY_PACK_MENU, INDUSTRY_INSTALL_MENU, INDUSTRY_INSTALLED_MENU, MCP_MENU, MCP_GOVERNANCE_MENU, SKILL_MENU,
  CLARIFY_MENU, GUARDRAIL_MENU, POLISH_MENU, INSPECT_MENU, RELEASE_MENU, MEMORY_MENU, MEMORY_GOVERNANCE_MENU, MODEL_ROUTE_MENU, INFER_ROUTE_MENU, SUPPLY_SECURITY_MENU, BATCH_MENU, WORKBENCH_MENU, VISUAL_DELIVERY_MENU
]

function regroupMenus(serverRouters) {
  const byPath = new Map()
  const others = []
  for (const node of serverRouters || []) {
    if (node.path === '/gen') {
      for (const child of node.children || []) byPath.set(child.path, child)
    } else {
      others.push(node)
    }
  }
  for (const menu of STATIC_MENUS) byPath.set(menu.path, menu)

  const groups = FUNCTION_GROUPS.map(g => {
    const children = []
    for (const key of g.order) {
      if (key === '@industry') {
        const industryChildren = ['/gen/industry-pack', '/gen/industry-pack/install', '/gen/industry-pack/installed']
          .map(p => byPath.get(p)).filter(Boolean)
          .map(n => ({ ...n, title: TITLE_OVERRIDES[n.path] || n.title }))
        children.push({ id: 'fg_industry', title: '行业范式', icon: 'Menu', type: 1, path: '/gen-industry', children: industryChildren })
      } else {
        const node = byPath.get(key)
        if (node) children.push({ ...node, title: TITLE_OVERRIDES[key] || node.title })
      }
    }
    return { id: g.id, title: g.title, icon: g.icon, type: 1, path: g.path, children }
  })

  // V9.27：把后端平铺的「系统监控 / 测试中心 / 验证中心」归入「系统管理」目录
  const SUB_SYSTEM_PATHS = ['/monitor', '/test', '/tc/center']
  const sysIndex = others.findIndex(n => n.path === '/system')
  if (sysIndex >= 0) {
    const subs = SUB_SYSTEM_PATHS.map(p => {
      const idx = others.findIndex(n => n.path === p)
      return idx >= 0 ? others.splice(idx, 1)[0] : null
    }).filter(Boolean)
    // splice 可能前移 sys 的下标，重新定位
    const cur = others.findIndex(n => n.path === '/system')
    if (cur >= 0) {
      others[cur] = { ...others[cur], children: [...(others[cur].children || []), ...subs] }
    }
  }

  // 后端新增但未登记的 /gen 子项保底挂到第一组，避免菜单丢失
  const claimed = new Set()
  groups.forEach(g => g.children.forEach(c => {
    if (c.type === 1) (c.children || []).forEach(x => claimed.add(x.path))
    else claimed.add(c.path)
  }))
  byPath.forEach((node, path) => {
    if (!claimed.has(path)) groups[0].children.push({ ...node, title: TITLE_OVERRIDES[path] || node.title })
  })

  return groups.concat(others)
}

// 一次性把所有页面收进 map，运行时按字符串取组件（Vite import.meta.glob 静态收集依赖）
const viewModules = import.meta.glob('@/views/**/*.vue', { eager: true })

function resolveComponent(component, menuId) {
  if (!component) {
    return null
  }
  const clean = String(component).replace(/^\/+/, '').replace(/\.vue$/, '')
  // Vite 的 import.meta.glob 在 dev/build 下 key 形如 "/src/views/xxx.vue"（alias @ 会被解析），
  // 源码里按 "@/views/xxx.vue" 取永远取不到，导致所有菜单被误判为"未绑定页面"。
  // 兼容两种形式：直接 key + 按路径后缀匹配。
  const key = `@/views/${clean}.vue`
  let mod = viewModules[key] || viewModules[`/src/views/${clean}.vue`]
  if (!mod) {
    const suffix = `/${clean}.vue`
    const hit = Object.keys(viewModules).find(k => k.endsWith(suffix))
    if (hit) mod = viewModules[hit]
  }
  if (mod) {
    // import.meta.glob eager 返回模块对象，SFC 的组件定义在 .default 上
    return mod.default || mod
  }
  // 菜单配了不存在的组件：不白屏、不落 404，给一个能看懂原因的占位页
  // eslint-disable-next-line no-console
  console.warn(`[动态路由] 菜单 ${menuId} 的组件 "${component}" 不存在（期望 src/views/${clean}.vue），已降级为占位页`)
  return () => import('@/views/error-page/not-implemented.vue')
}

function metaOf(node) {
  return {
    title: node.title,
    icon: node.icon || undefined,
    perms: node.perms || undefined,
    menuId: node.id
  }
}

function leafRoute(node) {
  return {
    path: node.path,
    name: `Menu${node.id}`,
    component: resolveComponent(node.component, node.id),
    meta: metaOf(node)
  }
}

/**
 * 菜单树 -> 路由表
 *
 * 目录（type=1）用 Layout 包一层，子菜单按绝对路径挂进去；
 * 顶层菜单（type=2）也用 Layout 包一层，子路由 path 为空串复用父级 URL，
 * 这样 98% 的"单页菜单"不会在侧边栏多出一层空目录。
 */
function buildRoutes(menus) {
  const routes = []
  const leafPaths = []
  for (const node of menus || []) {
    const children = node.children || []
    if (node.type === 1 || children.length > 0) {
      const kids = []
      for (const child of children) {
        if (child.type === 1) {
          // 三级目录：孙节点摊平挂到父路由，目录本身补 redirect 兜底
          // （侧边栏 flyout 会把目录渲染成不可点击的分组标题，但直接访问 URL/旧书签仍可达）
          const grandkids = child.children || []
          for (const grand of grandkids) {
            kids.push(leafRoute(grand))
          }
          if (grandkids.length > 0) {
            routes.push({ path: child.path, redirect: grandkids[0].path, hidden: true })
          }
        } else {
          kids.push(leafRoute(child))
        }
      }
      const route = {
        path: node.path,
        component: Layout,
        meta: metaOf(node),
        children: kids
      }
      if (kids.length > 0) {
        route.redirect = kids[0].path
        leafPaths.push(...kids.map(k => k.path))
      }
      routes.push(route)
    } else {
      routes.push({
        path: node.path,
        component: Layout,
        meta: metaOf(node),
        children: [{ ...leafRoute(node), path: '' }]
      })
      leafPaths.push(node.path)
    }
  }
  return { routes, leafPaths }
}

function collectPaths(menus, acc = []) {
  for (const node of menus || []) {
    if (node.path) {
      acc.push(node.path)
    }
    if (node.children && node.children.length) {
      collectPaths(node.children, acc)
    }
  }
  return acc
}

const state = {
  // 已注册到 router 的路由
  routes: [],
  // 后端下发的原始菜单树（侧边栏直接用它渲染）
  menus: [],
  // 系统全部菜单路径（区分 404 与 403）
  allPaths: [],
  // 当前用户可访问的路径
  accessiblePaths: [],
  superAdmin: false,
  loaded: false
}

const mutations = {
  SET_ROUTES(state, payload) {
    state.routes = payload.routes
    state.menus = payload.menus
    state.allPaths = payload.allPaths
    state.accessiblePaths = payload.accessiblePaths
    state.superAdmin = payload.superAdmin
    state.loaded = true
  },
  RESET_STATE(state) {
    state.routes = []
    state.menus = []
    state.allPaths = []
    state.accessiblePaths = []
    state.superAdmin = false
    state.loaded = false
  }
}

const actions = {
  generateRoutes({ commit }) {
    return getRouters().then(res => {
      const data = res.data || {}
      const menus = regroupMenus(data.routers || [])
      const { routes, leafPaths } = buildRoutes(menus)
      // 兼容旧书签：/gen 历史上是代码生成目录，重定向到新的第一个功能组
      routes.push({ path: '/gen', redirect: leafPaths[0] || '/gen/project', hidden: true })
      // 根路径按角色落到"第一个能进的页面"，避免非管理员登录后停在空白 dashboard
      if (leafPaths.length > 0) {
        routes.push({ path: '/', redirect: leafPaths[0], hidden: true })
      }
      // 兜底 404 必须最后注册；用组件而不是 redirect，让守卫有机会先把
      // "菜单里存在但无权访问"的路径导去 403
      routes.push({
        path: '/:pathMatch(.*)*',
        component: () => import('@/views/error-page/404.vue'),
        meta: { title: '404' }
      })
      // allPaths 由菜单树自动收集，避免历史硬编码漏项导致 404/403 误判
      const systemPaths = (data.allPaths || []).filter(p => p !== '/gen')
      const allPaths = systemPaths.concat(collectPaths(menus))
      commit('SET_ROUTES', {
        routes,
        menus,
        allPaths: Array.from(new Set(allPaths)),
        accessiblePaths: collectPaths(menus),
        superAdmin: !!data.superAdmin
      })
      return routes
    })
  }
}

export default {
  namespaced: true,
  state,
  mutations,
  actions
}
