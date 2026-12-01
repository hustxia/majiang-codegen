<template>
  <svg
    class="brand-logo"
    :style="{ width: size + 'px', height: size + 'px' }"
    viewBox="0 0 96 96"
    xmlns="http://www.w3.org/2000/svg"
    aria-label="码匠 CodeGen"
  >
    <defs>
      <linearGradient id="cgBadge" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0" stop-color="#5f8bff"/>
        <stop offset="0.55" stop-color="#3b6aef"/>
        <stop offset="1" stop-color="#2b53d8"/>
      </linearGradient>
      <linearGradient id="cgHammer" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" stop-color="#ffd76e"/>
        <stop offset="1" stop-color="#ffb340"/>
      </linearGradient>
    </defs>
    <rect x="4" y="4" width="88" height="88" rx="24" fill="url(#cgBadge)"/>
    <rect x="4" y="4" width="88" height="88" rx="24" fill="none" stroke="#ffffff" stroke-opacity="0.18" stroke-width="1.5"/>
    <path d="M75 13.5l2.9 6.6 6.6 2.9-6.6 2.9-2.9 6.6-2.9-6.6-6.6-2.9 6.6-2.9z" fill="#ffd35c"/>
    <path d="M33 36 L21 48 L33 60" fill="none" stroke="#ffffff" stroke-width="7" stroke-linecap="round" stroke-linejoin="round"/>
    <path d="M63 36 L75 48 L63 60" fill="none" stroke="#ffffff" stroke-width="7" stroke-linecap="round" stroke-linejoin="round"/>
    <g transform="rotate(15 48 50)">
      <rect x="44.5" y="34" width="7" height="38" rx="3.5" fill="#ffffff"/>
      <rect x="36" y="25" width="24" height="11" rx="5" fill="url(#cgHammer)"/>
    </g>
  </svg>
</template>

<script>
/** 码匠 CodeGen 品牌标识（内联 SVG，多实例渐变 id 一致不影响渲染） */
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
