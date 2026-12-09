import { useEffect, useState } from 'react'
import {
  listarReclamos,
  cambiarEstadoReclamo,
  cambiarPrioridadReclamo,
  eliminarReclamo
} from '../api/reclamos'

export default function ReclamoList() {
  const [reclamos, setReclamos] = useState([])
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')
  const [actualizando, setActualizando] = useState(null)

  async function cargarReclamos() {
    try {
      setCargando(true)
      setError('')

      const datos = await listarReclamos()

      setReclamos(Array.isArray(datos) ? datos : [])
    } catch (e) {
      setError(e.message)
    } finally {
      setCargando(false)
    }
  }

  async function actualizarEstado(id, estado) {
    try {
      setActualizando(id)
      setError('')

      await cambiarEstadoReclamo(id, estado)

      await cargarReclamos()
    } catch (e) {
      setError(e.message)
    } finally {
      setActualizando(null)
    }
  }

  async function actualizarPrioridad(id, prioridad) {
    try {
      setActualizando(id)
      setError('')

      await cambiarPrioridadReclamo(id, prioridad)

      await cargarReclamos()
    } catch (e) {
      setError(e.message)
    } finally {
      setActualizando(null)
    }
  }

  async function eliminar(id) {
    const confirmar = window.confirm(
      '¿Estás seguro de eliminar este reclamo?'
    )

    if (!confirmar) return

    try {
      setActualizando(id)
      setError('')

      await eliminarReclamo(id)

      await cargarReclamos()
    } catch (e) {
      setError(e.message)
    } finally {
      setActualizando(null)
    }
  }

  function formatearFecha(fecha) {
    if (!fecha) return '-'

    return new Date(fecha).toLocaleString('es-PE', {
      dateStyle: 'short',
      timeStyle: 'short'
    })
  }

  function nombreTipo(tipo) {
    const tipos = {
      RECLAMO: 'Reclamo',
      FALLA: 'Falla',
      AVERIA: 'Avería'
    }

    return tipos[tipo] || tipo
  }

  function nombrePrioridad(prioridad) {
    const prioridades = {
      BAJA: 'Baja',
      MEDIA: 'Media',
      ALTA: 'Alta'
    }

    return prioridades[prioridad] || prioridad
  }

  function nombreEstado(estado) {
    const estados = {
      PENDIENTE: 'Pendiente',
      EN_PROCESO: 'En proceso',
      RESUELTO: 'Resuelto',
      CERRADO: 'Cerrado'
    }

    return estados[estado] || estado
  }

  useEffect(() => {
    cargarReclamos()
  }, [])

  if (cargando) {
    return <p>Cargando reclamos...</p>
  }

  return (
    <section className="panel">
      <div className="panel-titulo">
        <div>
          <h2>Gestión de reclamos</h2>
          <p>Consulta y administra las fallas, averías y reclamos registrados.</p>
        </div>

        <button onClick={cargarReclamos}>
          Actualizar
        </button>
      </div>

      {error && (
        <p className="campo-error" role="alert">
          {error}
        </p>
      )}

      <div className="barra-busqueda">
        <div>
          <strong>Total de reclamos:</strong> {reclamos.length}
        </div>
        <div>
          <strong>Pendientes:</strong>{' '}
          {reclamos.filter(r => r.estado === 'PENDIENTE').length}
        </div>
      </div>

      {reclamos.length === 0 ? (
        <p>No hay reclamos registrados.</p>
      ) : (
        <div className="tabla-contenedor">
          <table>
            <thead>
              <tr>
                <th>ID</th>
                <th>Cliente</th>
                <th>Tipo</th>
                <th>Descripción</th>
                <th>Fecha</th>
                <th>Prioridad</th>
                <th>Estado</th>
                <th>Acciones</th>
              </tr>
            </thead>

            <tbody>
              {reclamos.map((reclamo) => (
                <tr key={reclamo.id}>
                  <td>{reclamo.id}</td>

                  <td>
                    {reclamo.clienteNombre || `Cliente #${reclamo.clienteId}`}
                  </td>

                  <td>{nombreTipo(reclamo.tipo)}</td>

                  <td>{reclamo.descripcion}</td>

                  <td>{formatearFecha(reclamo.fechaRegistro)}</td>

                  <td>
                    <select
                      aria-label={`Prioridad del reclamo ${reclamo.id}`}
                      value={reclamo.prioridad}
                      disabled={actualizando === reclamo.id}
                      onChange={(e) =>
                        actualizarPrioridad(reclamo.id, e.target.value)
                      }
                    >
                      <option value="BAJA">Baja</option>
                      <option value="MEDIA">Media</option>
                      <option value="ALTA">Alta</option>
                    </select>

                    <span className="etiqueta">
                      {nombrePrioridad(reclamo.prioridad)}
                    </span>
                  </td>

                  <td>
                    <select
                      aria-label={`Estado del reclamo ${reclamo.id}`}
                      value={reclamo.estado}
                      disabled={actualizando === reclamo.id}
                      onChange={(e) =>
                        actualizarEstado(reclamo.id, e.target.value)
                      }
                    >
                      <option value="PENDIENTE">Pendiente</option>
                      <option value="EN_PROCESO">En proceso</option>
                      <option value="RESUELTO">Resuelto</option>
                      <option value="CERRADO">Cerrado</option>
                    </select>
                  </td>

                  <td>
                    <div className="acciones-tabla">
                      <button
                        type="button"
                        className="secundario"
                        disabled={actualizando === reclamo.id}
                        onClick={() => eliminar(reclamo.id)}
                      >
                        Eliminar
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}