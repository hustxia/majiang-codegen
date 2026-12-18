<template>
  <div class="login-container">
    <!-- 左：品牌工程面板。文案沿用原登录页 tagline，一字不改 -->
    <aside class="brand-panel">
      <div class="brand-top">
        <BrandLogo :size="38" class="brand-mark" />
        <span class="brand-name">码匠 <span class="brand-name-en">CodeGen</span></span>
      </div>
      <div class="brand-body">
        <p class="tagline">输入数据库表结构，一键生成可编译、可运行的<br><span class="tagline-line"><span class="tagline-en">Spring Boot 3 + Vue3</span> <span class="tagline-accent">全栈业务系统</span></span></p>
        <div class="brand-rule"></div>
      </div>
    </aside>

    <!-- 右：表单区。所有文案沿用原登录页 -->
    <main class="form-panel">
      <div class="form-center">
        <p class="lead">多项目代码生成 · 模板管理 · 生成台账</p>

        <el-form
          ref="loginForm"
          :model="loginForm"
          :rules="loginRules"
          class="login-form"
          label-position="left"
        >
          <el-form-item prop="username">
            <el-input
              v-model="loginForm.username"
              placeholder="用户名"
            >
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>

          <el-form-item prop="password">
            <el-input
              v-model="loginForm.password"
              type="password"
              placeholder="密码"
              show-password
              @keyup.enter="handleLogin"
            >
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>

          <el-button
            :loading="loading"
            type="primary"
            class="login-btn"
            @click.prevent="handleLogin"
          >
            登 录
          </el-button>

          <div class="login-tip">
            <el-icon><InfoFilled /></el-icon> 默认账号：admin / admin123
          </div>
        </el-form>

        <a
          class="star-note"
          href="https://github.com/hustxia/majiang-codegen"
          target="_blank"
          rel="noopener"
        >
          <span class="star-icon">★</span>
          帮你省下了写 CRUD 的时间？点个 Star，让更多开发者少写一天 CRUD
        </a>

        <div class="footer-note">码匠 CodeGen Platform · Spring Boot 3 + Vue3</div>
      </div>
    </main>
  </div>
</template>

<script>
import BrandLogo from '@/components/BrandLogo'

export default {
  name: 'LoginPage',
  components: { BrandLogo },
  data() {
    return {
      loading: false,
      loginForm: {
        username: 'admin',
        password: 'admin123'
      },
      loginRules: {
        username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
        password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
      }
    }
  },
  methods: {
    handleLogin() {
      this.$refs.loginForm.validate(valid => {
        if (!valid) return
        this.loading = true
        this.$store.dispatch('user/login', this.loginForm)
          .then(() => {
            this.$router.push(this.$route.query.redirect || '/gen/table')
          })
          .catch(() => {
            // 具体错误信息（如"用户名或密码错误"）已由 request 拦截器统一提示，这里不重复弹
          })
          .finally(() => {
            this.loading = false
          })
      })
    }
  }
}
</script>

<style scoped>
/* 登录页不提供主题切换入口：皮肤来自「已保存的主题偏好」，
   由 public/index.html 内联脚本首帧注入，或登录成功后 applyTheme 更新。
   全部颜色走 --cg-* token，禁止硬编码覆盖亮/暗双主题。 */
.login-container {
  display: grid;
  grid-template-columns: 46% 54%;
  min-height: 100%;
  background: var(--cg-bg-page);
}

/* ===== 左：品牌工程面板 ===== */
.brand-panel {
  position: relative;
  overflow: hidden;
  background: linear-gradient(160deg, var(--cg-aside-from) 0%, var(--cg-aside-to) 100%);
  color: var(--cg-aside-text);
  padding: 52px 60px 44px;
  display: flex;
  flex-direction: column;
}
/* 工程图纸细网格：装饰但克制，低对比 */
.brand-panel::before {
  content: '';
  position: absolute;
  inset: 0;
  pointer-events: none;
  background-image:
    linear-gradient(to right, rgba(255, 255, 255, 0.035) 1px, transparent 1px),
    linear-gradient(to bottom, rgba(255, 255, 255, 0.035) 1px, transparent 1px);
  background-size: 32px 32px;
  -webkit-mask-image: linear-gradient(120deg, #000 0%, transparent 78%);
  mask-image: linear-gradient(120deg, #000 0%, transparent 78%);
}
.brand-top {
  position: relative;
  display: flex;
  align-items: center;
  gap: 12px;
}
.brand-mark {
  border-radius: 9px;
  flex: none;
}
.brand-name {
  font-size: 17px;
  font-weight: 750;
  color: var(--cg-text-inverse);
  letter-spacing: 1px;
}
.brand-name-en {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-weight: 600;
  letter-spacing: 0;
}
.brand-body {
  position: relative;
  margin: auto 0;
  max-width: 560px;
}
.tagline {
  margin: 0;
  font-size: 40px;
  line-height: 1.45;
  font-weight: 680;
  color: var(--cg-text-inverse);
  letter-spacing: -0.4px;
}
.tagline-en {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 30px;
  font-weight: 600;
  letter-spacing: -0.6px;
}
.tagline-line {
  display: inline-block;
  white-space: nowrap;
}
.tagline-accent {
  color: var(--cg-primary-hover);
}
.brand-rule {
  margin-top: 34px;
  width: 56px;
  height: 2px;
  background: var(--cg-primary-hover);
  opacity: 0.8;
}

/* ===== 右：表单区 ===== */
.form-panel {
  display: flex;
  flex-direction: column;
  padding: 52px 64px 40px;
  background: var(--cg-bg-page);
}
.form-center {
  margin: auto 0;
  width: 100%;
  max-width: 388px;
}
.lead {
  margin: 0;
  font-size: 13px;
  color: var(--cg-text-secondary);
  line-height: 1.7;
  letter-spacing: 0.3px;
}
.login-form {
  margin-top: 30px;
}
.login-form :deep(.el-form-item) {
  margin-bottom: 18px;
}
.login-form :deep(.el-input__wrapper) {
  height: var(--cg-control-h);
  border-radius: var(--cg-radius-sm);
  background: var(--cg-bg-container);
  box-shadow: 0 0 0 1px var(--cg-border) inset;
}
.login-form :deep(.el-input__wrapper:focus-within) {
  box-shadow: 0 0 0 1px var(--cg-primary-solid) inset, 0 0 0 3px var(--cg-primary-ring);
}
.login-form :deep(.el-input__inner) {
  color: var(--cg-text);
}
.login-btn {
  width: 100%;
  height: var(--cg-control-h);
  margin-top: 8px;
  font-size: 16px;
  font-weight: 650;
  letter-spacing: 4px;
  border: none;
  border-radius: var(--cg-radius-sm);
  background: var(--cg-primary-solid);
}
.login-btn:hover,
.login-btn:focus {
  background: var(--cg-primary-active);
}

/* 原文案：默认账号：admin / admin123 */
.login-tip {
  margin-top: 16px;
  text-align: center;
  font-size: 12px;
  color: var(--cg-text-placeholder);
}

/* 原文案：Star CTA。整页唯一转化点，视觉加强但文案一字不改 */
.star-note {
  margin-top: 24px;
  display: flex;
  align-items: flex-start;
  gap: 9px;
  padding: 13px 16px;
  border-radius: var(--cg-radius-sm);
  font-size: 13px;
  font-weight: 650;
  line-height: 1.6;
  color: #6b5200;
  background: linear-gradient(90deg, #fff6d8 0%, #fffbea 100%);
  border: 1px solid #e8cf7a;
  border-left: 3px solid #d9a800;
  text-decoration: none;
  transition: background 0.2s, transform 0.2s, box-shadow 0.2s;
}
.star-note:hover {
  background: #ffefc4;
  transform: translateY(-1px);
  box-shadow: 0 6px 16px rgba(180, 140, 0, 0.16);
}
.star-icon {
  font-size: 16px;
  color: #c79100;
  flex: none;
}

/* 原文案：码匠 CodeGen Platform · Spring Boot 3 + Vue3 */
.footer-note {
  margin-top: 22px;
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 10px;
  color: var(--cg-text-placeholder);
  letter-spacing: 0.5px;
}

@media (max-width: 960px) {
  .login-container { grid-template-columns: 1fr; }
  .brand-panel { display: none; }
  .form-panel { padding: 40px 24px; min-height: 100vh; }
}
</style>
