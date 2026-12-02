// Cliente da API RU Fácil. O token fica no localStorage (sessão de 7 dias).
const BASE = import.meta.env.VITE_API_URL || 'http://localhost:8080'

export function getToken() {
  return localStorage.getItem('rufacil.token')
}

export function setToken(t) {
  if (t) localStorage.setItem('rufacil.token', t)
  else localStorage.removeItem('rufacil.token')
}

export async function api(caminho, { metodo = 'GET', corpo } = {}) {
  const headers = { 'Content-Type': 'application/json' }
  const t = getToken()
  if (t) headers.Authorization = `Bearer ${t}`
  const res = await fetch(BASE + caminho, { method: metodo, headers, body: corpo ? JSON.stringify(corpo) : undefined })
  if (res.status === 401 && t) {
    setToken(null)
    window.location.reload()
  }
  const texto = await res.text()
  const dados = texto ? JSON.parse(texto) : null
  if (!res.ok) throw new Error(dados?.erro || `Erro ${res.status}`)
  return dados
}

export const reais = (c) => (c / 100).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })

export const dataBR = (iso) => {
  const [a, m, d] = iso.split('-')
  const dia = new Date(+a, +m - 1, +d).toLocaleDateString('pt-BR', { weekday: 'short' })
  return `${dia.replace('.', '')}, ${d}/${m}`
}

export const hojeISO = () => {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}
