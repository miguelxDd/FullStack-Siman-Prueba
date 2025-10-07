import { createRESTService } from './api';
import api from './api';

/**
 * Servicio para gestión de Stock (Producto-Bodega)
 */
const stockService = {
    ...createRESTService('stock'),
    
    /**
     * Asignar producto a bodega
     */
    asignarProducto: async (data) => {
        const response = await api.post('/stock/asignar', data);
        return response.data;
    },
    
    /**
     * Obtener stock con filtros de rango
     */
    listarConRangos: async (lazyParams, filtrosRango = {}) => {
        const params = {
            ...lazyParams,
            stockMin: filtrosRango.stockMin,
            stockMax: filtrosRango.stockMax,
            soloAlertas: filtrosRango.soloAlertas || false
        };
        
        const response = await api.get('/stock', { params });
        return response.data;
    }
};

export default stockService;
