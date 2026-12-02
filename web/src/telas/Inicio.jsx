import { useEffect, useState } from 'react'
import { api, dataBR, hojeISO, reais } from '../api'

export default function Inicio({ usuario, irPara }) {
  const [hoje, setHoje] = useState([])
  const [reservas, setReservas] = useState([])

  useEffect(() => {
    api('/cardapio').then((c) => setHoje(c.filter((r) => r.data === hojeISO()))).catch(() => {})
    api('/reservas').then((r) => setReservas(r.filter((x) => x.status === 'ATIVA'))).catch(() => {})
  }, [])

  return (
    <>
      <div className="card">
        <div className="suave">Olá, {usuario.nome.split(' ')[0]}</div>
        <div className="saldo">{reais(usuario.saldoCentavos)}</div>
        <div className="suave">
          {usuario.bloqueadoCentavos > 0 && <>{reais(usuario.bloqueadoCentavos)} bloqueado em reservas · </>}
          Refeição: {usuario.bolsista ? 'gratuita (bolsista)' : reais(usuario.precoRefeicaoCentavos)}
        </div>
        <button className="btn sec" onClick={() => irPara('carteira')}>Recarregar via Pix</button>
      </div>

      <div className="card">
        <h2>Hoje</h2>
        {hoje.length === 0 && <div className="suave">Sem refeições hoje.</div>}
        {hoje.map((r) => (
          <div key={r.id} style={{ marginBottom: 10 }}>
            <h3>{r.tipo === 'ALMOCO' ? 'Almoço' : 'Jantar'} <span className="suave">· reservas até {r.limiteReserva}</span></h3>
            <div>{r.principal} · {r.acompanhamentos}</div>
            <div className="suave">🌱 Vegetariano: {r.vegetariano}</div>
          </div>
        ))}
        <button className="btn" onClick={() => irPara('cardapio')}>Reservar refeição</button>
        <button className="btn sec" onClick={() => irPara('qr')}>Meu QR Code</button>
      </div>

      {reservas.length > 0 && (
        <div className="card">
          <h2>Minhas reservas</h2>
          {reservas.map((r) => (
            <div key={r.id} className="linha" style={{ padding: '6px 0' }}>
              <span>{dataBR(r.data)} · {r.tipo === 'ALMOCO' ? 'Almoço' : 'Jantar'}</span>
              <span className="suave">{r.prato}</span>
            </div>
          ))}
        </div>
      )}
    </>
  )
}
