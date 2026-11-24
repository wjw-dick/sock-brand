type ToastKind = 'info' | 'success'

let toastTimer: number | undefined

export function toast(message: string, kind: ToastKind = 'info') {
  if (!message) {
    return
  }
  let el = document.getElementById('app-toast')
  if (!el) {
    el = document.createElement('div')
    el.id = 'app-toast'
    el.className = 'app-toast'
    document.body.appendChild(el)
  }
  el.textContent = message
  el.classList.toggle('is-success', kind === 'success')
  el.classList.add('is-show')
  window.clearTimeout(toastTimer)
  toastTimer = window.setTimeout(() => {
    el?.classList.remove('is-show')
  }, 2200)
}

export function confirmDialog(message: string): boolean {
  return window.confirm(message)
}
