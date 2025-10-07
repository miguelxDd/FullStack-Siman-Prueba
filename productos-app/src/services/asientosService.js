import api, { createRESTService, serializeLazyParams } from './api';

const BASE_URL = '/asientos';

/**
 * Servicio para asientos contables.
 * Extiende el servicio REST genérico con métodos personalizados.
 */
const asientosService = {
  ...createRESTService('asientos'),

  /**
   * Listar asientos contables con filtros.
   * @param {Object} lazyParams - Parámetros de lazy loading
   * @param {Object} filtros - Filtros { origen, fechaInicio, fechaFin, estado }
   * @returns {Promise<Object>} - Response con asientos
   */
  async listar(lazyParams, filtros = {}) {
    try {
      const queryParams = new URLSearchParams(serializeLazyParams(lazyParams));
      
      // Filtros adicionales
      if (filtros.origen) {
        queryParams.append('origen', filtros.origen);
      }
      if (filtros.fechaInicio) {
        queryParams.append('fechaInicio', filtros.fechaInicio);
      }
      if (filtros.fechaFin) {
        queryParams.append('fechaFin', filtros.fechaFin);
      }
      if (filtros.estado) {
        queryParams.append('estado', filtros.estado);
      }

      const response = await api.get(`${BASE_URL}?${queryParams.toString()}`);
      return response.data;
    } catch (error) {
      console.error('Error al listar asientos:', error);
      throw error;
    }
  },

  /**
   * Obtener detalle de un asiento contable (incluye líneas).
   * @param {number} id - ID del asiento
   * @returns {Promise<Object>} - Asiento con líneas de debe/haber
   */
  async obtenerConDetalle(id) {
    try {
      const response = await api.get(`${BASE_URL}/${id}`);
      return response.data;
    } catch (error) {
      console.error('Error al obtener asiento:', error);
      throw error;
    }
  }
};

export default asientosService;
