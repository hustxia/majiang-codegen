<template>
  <svg
    class="brand-logo"
    :style="{ width: size + 'px', height: size + 'px' }"
    viewBox="0 0 128 128"
    xmlns="http://www.w3.org/2000/svg"
    aria-label="码匠 CodeGen"
    role="img"
  >
    <title>码匠 CodeGen</title>
    <defs>
      <linearGradient id="mjAppBadge" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0" stop-color="#5f8bff"/>
        <stop offset="0.55" stop-color="#3b6aef"/>
        <stop offset="1" stop-color="#2249c8"/>
      </linearGradient>
      <linearGradient id="mjAppHammer" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" stop-color="#ffd97a"/>
        <stop offset="1" stop-color="#ffab2e"/>
      </linearGradient>
    </defs>

    <!-- 品牌徽章 -->
    <rect x="2" y="2" width="124" height="124" rx="32" fill="url(#mjAppBadge)"/>
    <rect x="2.75" y="2.75" width="122.5" height="122.5" rx="31.25" fill="none" stroke="#ffffff" stroke-opacity="0.25" stroke-width="1.5"/>

    <!-- 8 阶段轨道刻度 -->
    <g fill="#ffffff" fill-opacity="0.42">
      <rect x="62" y="12" width="4" height="8" rx="2"/>
      <rect x="62" y="108" width="4" height="8" rx="2"/>
      <rect x="12" y="62" width="8" height="4" rx="2"/>
      <rect x="108" y="62" width="8" height="4" rx="2"/>
      <rect x="28" y="28" width="7" height="4" rx="2" transform="rotate(45 31.5 30)"/>
      <rect x="93" y="28" width="7" height="4" rx="2" transform="rotate(-45 96.5 30)"/>
      <rect x="28" y="96" width="7" height="4" rx="2" transform="rotate(-45 31.5 98)"/>
      <rect x="93" y="96" width="7" height="4" rx="2" transform="rotate(45 96.5 98)"/>
    </g>

    <!-- 代码括号 -->
    <path d="M48 44 L33 64 L48 84" fill="none" stroke="#ffffff" stroke-width="9" stroke-linecap="round" stroke-linejoin="round"/>
    <path d="M80 44 L95 64 L80 84" fill="none" stroke="#ffffff" stroke-width="9" stroke-linecap="round" stroke-linejoin="round"/>

    <!-- 匠人锤 -->
    <g transform="rotate(16 64 64)">
      <rect x="61" y="50" width="6" height="40" rx="3" fill="#ffffff"/>
      <rect x="50" y="40" width="28" height="13" rx="5.5" fill="url(#mjAppHammer)"/>
    </g>

    <!-- 3 个人工卡点 -->
    <g fill="#ffd35c">
      <circle cx="48" cy="104" r="3.6"/>
      <circle cx="64" cy="106" r="3.6"/>
      <circle cx="80" cy="104" r="3.6"/>
    </g>
  </svg>
</template>

<script>
/**
 * 码匠 CodeGen 品牌标识（内联 SVG）。
 * 图形语义：代码括号 + 匠人锤 + 8 阶段轨道 + 3 个人工卡点。
 * 与 docs/assets/majiang-mark.svg 同源；多实例渐变 id 一致不影响渲染。
 */
export default {
  name: 'BrandLogo',
  props: {
    size: { type: Number, default: 40 }
  }
}
</script>

<style scoped>
.brand-logo { display: inline-block; flex-shrink: 0; }
</style>
