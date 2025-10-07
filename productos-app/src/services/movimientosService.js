import api from './api';
import { toast } from 'react-toastify';

/**
 * Servicio para Movimientos de Inventario
 */
const movimientosService = {
    /**
     * Registrar Existencia Inicial
     */
    registrarExistenciaInicial: async (data) => {
        const response = await api.post('/movimientos/existencias-iniciales', data);
        toast.success('Existencia inicial registrada exitosamente');
        return response.data;
    },
    
    /**
     * Registrar Entrada (compra/ajuste/devolución)
     */
    registrarEntrada: async (data) => {
        const response = await api.post('/movimientos/entradas', data);
        toast.success('Entrada registrada exitosamente');
        return response.data;
    },
    
    /**
     * Registrar Salida (venta/consumo/ajuste)
     */
    registrarSalida: async (data) => {
        const response = await api.post('/movimientos/salidas', data);
        toast.success('Salida registrada exitosamente');
        return response.data;
    },
    
    /**
     * Registrar Transferencia entre bodegas
     */
    registrarTransferencia: async (data) => {
        const response = await api.post('/movimientos/transferencias', data);
        toast.success('Transferencia registrada exitosamente');
        return response.data;
    },
    
    /**
     * Anular movimiento (ADMIN only)
     */
    anularMovimiento: async (id) => {
        await api.delete(`/movimientos/${id}/anular`);
        toast.success('Movimiento anulado exitosamente');
    },
    
    /**
     * Consultar kardex de producto-bodega
     */
    consultarKardex: async (productoId, bodegaId, fechaInicio, fechaFin) => {
        const response = await api.get('/kardex', {
            params: {
                productoId,
                bodegaId,
                fechaInicio,
                fechaFin
            }
        });
        return response.data;
    }
};

export default movimientosService;
