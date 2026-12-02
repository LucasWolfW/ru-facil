import { useState } from 'react'
import { api } from '../api'

export default function Login({ onEntrar }) {
  const [modo, setModo] = useState('entrar')
  const [f, setF] = useState({ nome: '', email: '', senha: '', perfil: 'ESTUDANTE', bolsista: false })
  const [erro, setErro] = useState('')
  const [enviando, setEnviando] = useState(false)
  const set = (k) => (e) => setF({ ...f, [k]: e.target.type === 'checkbox' ? e.target.checked : e.target.value })

  async function enviar(e) {
    e.preventDefault()
    setErro('')
    setEnviando(true)
    try {
      const r = modo === 'entrar'
        ? await api('/auth/login', { metodo: 'POST', corpo: { email: f.email, senha: f.senha } })
        : await api('/auth/cadastro', { metodo: 'POST', corpo: f })
      onEntrar(r.token, r.usuario)
    } catch (err) {
      setErro(err.message)
    } finally {
      setEnviando(false)
    }
  }

  return (
    <div className="login">
      <div className="marca">
        <div className="logo">RU</div>
        <h2 style={{ margin: '10px 0 0' }}>RU Fácil</h2>
        <div className="suave">Restaurante Universitário sem fila</div>
      </div>
      <form className="card" onSubmit={enviar}>
        <h2>{modo === 'entrar' ? 'Entrar' : 'Criar conta'}</h2>
        {erro && <div className="aviso erro">{erro}</div>}
        {modo === 'cadastro' && (
          <>
            <label>Nome</label>
            <input value={f.nome} onChange={set('nome')} required />
            <label>Perfil</label>
            <select value={f.perfil} onChange={set('perfil')}>
              <option value="ESTUDANTE">Estudante (R$ 2,60)</option>
              <option value="SERVIDOR">Servidor (R$ 6,50)</option>
              <option value="VISITANTE">Visitante (R$ 12,00)</option>
            </select>
            {f.perfil === 'ESTUDANTE' && (
              <label style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                <input type="checkbox" style={{ width: 'auto' }} checked={f.bolsista} onChange={set('bolsista')} />
                Bolsista do auxílio estudantil (gratuidade)
              </label>
            )}
          </>
        )}
        <label>E-mail</label>
        <input type="email" value={f.email} onChange={set('email')} required autoComplete="email" />
        <label>Senha</label>
        <input type="password" value={f.senha} onChange={set('senha')} required minLength={6} autoComplete="current-password" />
        <button className="btn" disabled={enviando}>{enviando ? 'Aguarde…' : modo === 'entrar' ? 'Entrar' : 'Criar conta'}</button>
        <button type="button" className="link" onClick={() => { setModo(modo === 'entrar' ? 'cadastro' : 'entrar'); setErro('') }}>
          {modo === 'entrar' ? 'Não tem conta? Cadastre-se' : 'Já tenho conta'}
        </button>
      </form>
    </div>
  )
}
