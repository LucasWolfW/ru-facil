import { useCallback, useEffect, useState } from 'react'
import { api, getToken, setToken } from './api'
import Login from './telas/Login'
import Inicio from './telas/Inicio'
import Cardapio from './telas/Cardapio'
import Carteira from './telas/Carteira'
import MeuQr from './telas/MeuQr'
import Catraca from './telas/Catraca'
import Admin from './telas/Admin'

const ABAS_USUARIO = [
  { id: 'inicio', nome: 'Início', icone: '🏠' },
  { id: 'cardapio', nome: 'Cardápio', icone: '🍽️' },
  { id: 'carteira', nome: 'Carteira', icone: '💳' },
  { id: 'qr', nome: 'Meu QR', icone: '▦' },
]
const ABAS_ADMIN = [
  { id: 'catraca', nome: 'Catraca', icone: '🚪' },
  { id: 'admin', nome: 'Gestão', icone: '📊' },
]

export default function App() {
  const [usuario, setUsuario] = useState(null)
  const [carregando, setCarregando] = useState(!!getToken())
  const [aba, setAba] = useState('inicio')

  const recarregarUsuario = useCallback(async () => {
    if (!getToken()) return
    try {
      setUsuario(await api('/me'))
    } finally {
      setCarregando(false)
    }
  }, [])

  useEffect(() => { recarregarUsuario() }, [recarregarUsuario])

  if (carregando) return <div className="login suave">Carregando…</div>
  if (!usuario) {
    return <Login onEntrar={(token, u) => { setToken(token); setUsuario(u); setAba(u.perfil === 'ADMIN' ? 'admin' : 'inicio') }} />
  }

  const admin = usuario.perfil === 'ADMIN'
  const abas = admin ? ABAS_ADMIN : ABAS_USUARIO
  const props = { usuario, recarregarUsuario, irPara: setAba }

  return (
    <div className="app">
      <header className="topo">
        <h1>RU Fácil</h1>
        <button onClick={() => { setToken(null); setUsuario(null) }}>Sair</button>
      </header>
      <main>
        {aba === 'inicio' && <Inicio {...props} />}
        {aba === 'cardapio' && <Cardapio {...props} />}
        {aba === 'carteira' && <Carteira {...props} />}
        {aba === 'qr' && <MeuQr {...props} />}
        {aba === 'catraca' && <Catraca />}
        {aba === 'admin' && <Admin />}
      </main>
      <nav className="abas">
        {abas.map((a) => (
          <button key={a.id} className={aba === a.id ? 'ativa' : ''} onClick={() => setAba(a.id)}>
            <span>{a.icone}</span>{a.nome}
          </button>
        ))}
      </nav>
    </div>
  )
}
