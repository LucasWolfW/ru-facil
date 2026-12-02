import { useCallback, useEffect, useState } from 'react'
import { api, dataBR, hojeISO } from '../api'

// Gestão: publicar cardápio (RN12, RN14) e painel previsão × realizado (RN15).
export default function Admin() {
  const [painel, setPainel] = useState([])
  const [f, setF] = useState({ data: hojeISO(), tipo: 'ALMOCO', principal: '', vegetariano: '', acompanhamentos: 'Arroz · Feijão · Salada', alergenicos: '', capacidade: 400 })
  const [msg, setMsg] = useState(null)
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value })

  const carregar = useCallback(() => api('/admin/painel').then(setPainel), [])
  useEffect(() => { carregar() }, [carregar])

  async function publicar(e) {
    e.preventDefault()
    try {
      await api('/admin/cardapio', { metodo: 'POST', corpo: { ...f, capacidade: Number(f.capacidade) } })
      setMsg({ tipo: 'ok', texto: 'Cardápio publicado.' })
      carregar()
    } catch (err) {
      setMsg({ tipo: 'erro', texto: err.message })
    }
  }

  const max = Math.max(1, ...painel.map((l) => Math.max(l.previstas, l.realizadas)))
  const tot = painel.reduce((a, l) => ({ p: a.p + l.previstas, r: a.r + l.realizadas }), { p: 0, r: 0 })

  return (
    <>
      <div className="card">
        <h2>Previsão × Realizado – semana</h2>
        <div className="suave"><span style={{ color: '#66bb6a' }}>■</span> reservas (previsão) · <span style={{ color: 'var(--verde)' }}>■</span> passagens (realizado)</div>
        <div className="barras">
          {painel.map((l) => (
            <div className="barra" key={l.refeicaoId} title={`${l.data} ${l.tipo}: ${l.previstas} previstas, ${l.realizadas} realizadas`}>
              <div className="prev" style={{ height: `${(l.previstas / max) * 100}%` }} />
              <div className="real" style={{ height: `${(l.realizadas / max) * 100}%` }} />
            </div>
          ))}
        </div>
        <div className="legenda">{painel.map((l) => <span key={l.refeicaoId}>{dataBR(l.data).split(',')[0]}{l.tipo === 'ALMOCO' ? ' A' : ' J'}</span>)}</div>
        <div className="suave" style={{ marginTop: 10 }}>Semana: {tot.p} reservas · {tot.r} passagens{tot.p ? ` · comparecimento ${Math.round((tot.r / tot.p) * 100)}%` : ''}</div>
      </div>

      <form className="card" onSubmit={publicar}>
        <h2>Publicar cardápio</h2>
        {msg && <div className={`aviso ${msg.tipo}`}>{msg.texto}</div>}
        <div style={{ display: 'flex', gap: 8 }}>
          <div style={{ flex: 1 }}><label>Data</label><input type="date" value={f.data} onChange={set('data')} required /></div>
          <div style={{ flex: 1 }}><label>Refeição</label>
            <select value={f.tipo} onChange={set('tipo')}><option value="ALMOCO">Almoço</option><option value="JANTAR">Jantar</option></select>
          </div>
        </div>
        <label>Prato principal</label><input value={f.principal} onChange={set('principal')} required />
        <label>Opção vegetariana</label><input value={f.vegetariano} onChange={set('vegetariano')} required />
        <label>Acompanhamentos</label><input value={f.acompanhamentos} onChange={set('acompanhamentos')} />
        <label>Alergênicos</label><input value={f.alergenicos} onChange={set('alergenicos')} placeholder="ex.: glúten, lactose" />
        <label>Capacidade</label><input type="number" min="1" value={f.capacidade} onChange={set('capacidade')} />
        <button className="btn">Publicar</button>
      </form>
    </>
  )
}
