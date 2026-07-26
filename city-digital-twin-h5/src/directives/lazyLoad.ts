import type { Directive } from 'vue'

interface LazyImageOptions {
  src?: string
  placeholder?: string
  loadingClass?: string
  loadedClass?: string
  errorClass?: string
  threshold?: number
}

const defaultOptions: LazyImageOptions = {
  placeholder: '',
  loadingClass: 'lazy-loading',
  loadedClass: 'lazy-loaded',
  errorClass: 'lazy-error',
  threshold: 0.1,
}

let observer: IntersectionObserver | null = null

const createObserver = () => {
  if (observer) return observer
  
  observer = new IntersectionObserver(
    (entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          const img = entry.target as HTMLImageElement
          loadImage(img)
          observer?.unobserve(img)
        }
      })
    },
    {
      rootMargin: '100px',
      threshold: 0.1,
    }
  )
  
  return observer
}

const loadImage = (img: HTMLImageElement) => {
  const src = img.dataset.src
  if (!src) return

  const options = (img as any)._lazyOptions || defaultOptions
  
  img.classList.add(options.loadingClass)
  
  const imgEl = new Image()
  imgEl.onload = () => {
    img.src = src
    img.classList.remove(options.loadingClass)
    img.classList.add(options.loadedClass)
  }
  
  imgEl.onerror = () => {
    img.classList.remove(options.loadingClass)
    img.classList.add(options.errorClass)
    if (options.placeholder) {
      img.src = options.placeholder
    }
  }
  
  imgEl.src = src
}

export const vLazy: Directive<HTMLImageElement, string | LazyImageOptions> = {
  mounted(el, binding) {
    const options: LazyImageOptions = {
      ...defaultOptions,
      ...(typeof binding.value === 'object' ? binding.value : {}),
    }
    
    const src = typeof binding.value === 'string' ? binding.value : binding.value.src
    
    if (src) {
      el.dataset.src = src
    }
    
    if (options.placeholder) {
      el.src = options.placeholder
    }
    
    (el as any)._lazyOptions = options
    
    const observer = createObserver()
    observer.observe(el)
  },
  
  updated(el, binding) {
    const oldSrc = el.dataset.src
    const newSrc = typeof binding.value === 'string' ? binding.value : binding.value?.src
    
    if (newSrc && newSrc !== oldSrc) {
      el.dataset.src = newSrc
      const options = (el as any)._lazyOptions || defaultOptions
      el.classList.remove(options.loadedClass, options.errorClass)
      
      const observer = createObserver()
      observer.observe(el)
    }
  },
  
  unmounted(el) {
    observer?.unobserve(el)
  },
}

export const install = (app: any) => {
  app.directive('lazy', vLazy)
}

export default vLazy