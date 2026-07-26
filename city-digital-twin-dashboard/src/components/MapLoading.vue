<template>
  <div class="map-loading">
    <div class="map-loading__ring">
      <div class="map-loading__arc" />
    </div>
    <p class="map-loading__text">三维场景加载中</p>
    <p class="map-loading__sub">MAP ENGINE INITIALIZING</p>
    <div class="map-loading__bar">
      <span class="map-loading__bar-fill" />
    </div>
  </div>
</template>

<style scoped>
.map-loading {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 14px;
  background:
    radial-gradient(ellipse at center, rgba(0, 60, 120, 0.15) 0%, transparent 55%),
    var(--bs-bg-deep, #02060f);
}

.map-loading__ring {
  width: 56px;
  height: 56px;
  border: 1px solid rgba(0, 180, 255, 0.25);
  display: flex;
  align-items: center;
  justify-content: center;
}

.map-loading__arc {
  width: 40px;
  height: 40px;
  border: 2px solid transparent;
  border-top-color: var(--bs-primary, #00d4ff);
  border-right-color: var(--bs-primary-dim, #1989fa);
  animation: spin 0.85s linear infinite;
}

.map-loading__text {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 3px;
  color: var(--bs-text, #e8f4ff);
}

.map-loading__sub {
  margin: 0;
  font-size: 10px;
  letter-spacing: 2px;
  color: rgba(0, 180, 255, 0.5);
}

.map-loading__bar {
  width: 160px;
  height: 3px;
  background: rgba(0, 80, 160, 0.3);
  overflow: hidden;
}

.map-loading__bar-fill {
  display: block;
  height: 100%;
  width: 40%;
  background: linear-gradient(90deg, transparent, var(--bs-primary), transparent);
  animation: bar-slide 1.4s ease-in-out infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

@keyframes bar-slide {
  0% {
    transform: translateX(-100%);
  }
  100% {
    transform: translateX(350%);
  }
}
</style>
