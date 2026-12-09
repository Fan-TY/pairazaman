import { useEffect, useState } from 'react'
import { crearReclamo } from '../api/reclamos'
import { listarClientes } from '../api/clientes'

export default function ReclamoForm({ onGuardado, onCancelar }) {
  const [clienteId, setClienteId] = useState('')
  const [clientes, setClientes] = useState([])
  const [descripcion, setDescripcion] = useState('')
  const [tipo, setTipo] = useState('RECLAMO')
  const [prioridad, setPrioridad] = useState('MEDIA')
  const [error, setError] = useState('')
  const [cargandoClientes, setCargandoClientes] = useState(true)
  const [guardando, setGuardando] = useState(false)

  useEffect(() => {
    async function cargarClientes() {
      try {
        setCargandoClientes(true)
        const respuesta = await listarClientes()

        const lista = Array.isArray(respuesta)
          ? respuesta
          : respuesta?.content || []

        setClientes(lista)
      } catch (e) {
        setError('No se pudieron cargar los clientes: ' + e.message)
      } finally {
        setCargandoClientes(false)
      }
    }

    cargarClientes()
  }, [])

  function obtenerNombre(cliente) {
    return (
      cliente.nombresRazonSocial ||
      cliente.nombreCompleto ||
      cliente.nombre ||
      `Cliente #${cliente.id}`
    )
  }

  async function manejarEnvio(e) {
    e.preventDefault()
    setError('')

    if (!clienteId) {
      setError('Debes seleccionar un cliente.')
      return
    }

    if (!descripcion.trim()) {
      setError('Debes ingresar la descripción del reclamo.')
      return
    }

    if (descripcion.trim().length > 500) {
      setError('La descripción no puede superar los 500 caracteres.')
      return
    }

    try {
      setGuardando(true)

      await crearReclamo({
        clienteId: Number(clienteId),
        descripcion: descripcion.trim(),
        tipo,
        prioridad
      })

      setClienteId('')
      setDescripcion('')
      setTipo('RECLAMO')
      setPrioridad('MEDIA')

      if (onGuardado) {
        onGuardado()
      }
    } catch (e) {
      setError(e.message)
    } finally {
      setGuardando(false)
    }
  }

  return (
    <section className="panel">
      <div className="panel-titulo">
        <div>
          <h2>Registrar reclamo</h2>
          <p>Registra una falla, avería o reclamo reportado por un cliente.</p>
        </div>
      </div>

      <form className="formulario" onSubmit={manejarEnvio}>
        <label className="ancho-completo" htmlFor="clienteId">
          Cliente
          <select
            id="clienteId"
            value={clienteId}
            onChange={(e) => setClienteId(e.target.value)}
            required
            disabled={cargandoClientes || clientes.length === 0}
          >
            <option value="">
              {cargandoClientes
                ? 'Cargando clientes...'
                : clientes.length === 0
                  ? 'No hay clientes registrados'
                  : 'Selecciona un cliente'}
            </option>

            {clientes.map((cliente) => (
              <option key={cliente.id} value={cliente.id}>
                {obtenerNombre(cliente)} - ID: {cliente.id}
              </option>
            ))}
          </select>
        </label>

        <label htmlFor="tipo">
          Tipo de reclamo
          <select
            id="tipo"
            value={tipo}
            onChange={(e) => setTipo(e.target.value)}
            required
          >
            <option value="RECLAMO">Reclamo</option>
            <option value="FALLA">Falla del servicio</option>
            <option value="AVERIA">Avería técnica</option>
          </select>
        </label>

        <label htmlFor="prioridad">
          Prioridad
          <select
            id="prioridad"
            value={prioridad}
            onChange={(e) => setPrioridad(e.target.value)}
            required
          >
            <option value="BAJA">Baja</option>
            <option value="MEDIA">Media</option>
            <option value="ALTA">Alta</option>
          </select>
        </label>

        <label className="ancho-completo" htmlFor="descripcion">
          Descripción del reclamo
          <textarea
            id="descripcion"
            rows="5"
            maxLength={500}
            value={descripcion}
            onChange={(e) => setDescripcion(e.target.value)}
            placeholder="Describe detalladamente el problema reportado por el cliente..."
            required
          />
          <span>{descripcion.length}/500 caracteres</span>
        </label>

        {error && (
          <p className="campo-error ancho-completo" role="alert">
            {error}
          </p>
        )}

        <div className="acciones ancho-completo">
          <button
            type="submit"
            disabled={guardando || cargandoClientes || clientes.length === 0}
          >
            {guardando ? 'Registrando...' : 'Registrar reclamo'}
          </button>

          {onCancelar && (
            <button
              type="button"
              className="secundario"
              onClick={onCancelar}
              disabled={guardando}
            >
              Cancelar
            </button>
          )}
        </div>
      </form>
    </section>
  )
}