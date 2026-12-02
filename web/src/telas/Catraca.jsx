import { useState } from 'react'
import { api, reais } from '../api'

// Funcionalidade 5 (lado da catraca): valida o QR, debita e registra a passagem (RN11).
// No desenho final é o app Android da catraca; no MVP é esta tela do operador.
export default function Catraca() {
  const [token, setToken] = useState('')
  const [res, setRes] = useState(null)
  const [erro, setErro] = useState('')

  async function validar(e) {
    e.preventDefault()
    setErro('')
    try {
      setRes(await api('/acesso/validar', { metodo: 'POST', corpo: { token } }))
      setToken('')
    } catch (err) {
      setErro(err.message)
    }
  }

  return (
    <>
      <form className="card" onSubmit={validar}>
        <h2>Catraca</h2>
        <div className="suave">Leia o QR com o leitor (ele "digita" o código) ou cole o código copiado no app.</div>
        <label>Código do QR</label>
        <input value={token} onChange={(e) => setToken(e.target.value)} autoFocus placeholder="cole ou leia aqui" />
        <button className="btn" disabled={!token.trim()}>Validar</button>
      </form>
      {erro && <div className="aviso erro">{erro}</div>}
      {res && (
        <div className="card">
          <div className={`catraca ${res.liberado ? 'ok' : 'nao'}`}>{res.liberado ? '✔ LIBERADO' : '✖ NEGADO'}</div>
          {res.liberado ? (
            <div style={{ marginTop: 12 }}>
              <h3>{res.nome}</h3>
              <div className="suave">{res.perfil?.toLowerCase()} · {res.comReserva ? 'com reserva' : 'sem reserva (débito do saldo)'}</div>
              <div className="suave">{res.refeicao} · débito: {reais(res.debitoCentavos)}</div>
            </div>
          ) : (
            <div style={{ marginTop: 12 }}>{res.mensagem}</div>
          )}
        </div>
      )}
    </>
  )
}
