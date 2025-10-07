import api, { serializeLazyParams } from './api';

const BASE_URL = '/kardex';

/**
 * Servicio para consultar Kardex (histórico de movimientos).
 */
const kardexService = {
  /**
   * Consultar kardex con filtros.
   * @param {Object} lazyParams - Parámetros de lazy loading (PrimeReact DataTable)
   * @param {Object} filtros - Filtros adicionales { productoId, bodegaId, fechaInicio, fechaFin }
   * @returns {Promise<Object>} - Response con movimientos y saldos finales
   */
  async consultarKardex(lazyParams, filtros = {}) {
    try {
      const queryParams = new URLSearchParams(serializeLazyParams(lazyParams));
      
      // Agregar filtros adicionales
      if (filtros.productoId) {
        queryParams.append('productoId', filtros.productoId);
      }
      if (filtros.bodegaId) {
        queryParams.append('bodegaId', filtros.bodegaId);
      }
      if (filtros.fechaInicio) {
        queryParams.append('fechaInicio', filtros.fechaInicio);
      }
      if (filtros.fechaFin) {
        queryParams.append('fechaFin', filtros.fechaFin);
      }

      const response = await api.get(`${BASE_URL}?${queryParams.toString()}`);
      return response.data;
    } catch (error) {
      console.error('Error al consultar kardex:', error);
      throw error;
    }
  },

  /**
   * Exportar kardex a CSV.
   * @param {Object} filtros - Filtros { productoId, bodegaId, fechaInicio, fechaFin }
   * @returns {Blob} - Archivo CSV
   */
  async exportarCSV(filtros = {}) {
    try {
      const queryParams = new URLSearchParams();
      
      if (filtros.productoId) queryParams.append('productoId', filtros.productoId);
      if (filtros.bodegaId) queryParams.append('bodegaId', filtros.bodegaId);
      if (filtros.fechaInicio) queryParams.append('fechaInicio', filtros.fechaInicio);
      if (filtros.fechaFin) queryParams.append('fechaFin', filtros.fechaFin);

      const response = await api.get(`${BASE_URL}/export/csv?${queryParams.toString()}`, {
        responseType: 'blob'
      });

      // Crear descarga automática
      const url = window.URL.createObjectURL(new Blob([response.data]));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', `kardex_${new Date().getTime()}.csv`);
      document.body.appendChild(link);
      link.click();
      link.remove();

      return response.data;
    } catch (error) {
      console.error('Error al exportar kardex:', error);
      throw error;
    }
  }
};

export default kardexService;
