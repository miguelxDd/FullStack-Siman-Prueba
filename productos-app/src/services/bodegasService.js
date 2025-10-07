import { createRESTService } from './api';

/**
 * Servicio específico para Bodegas
 * Endpoint: /api/bodegas con CRUD completo
 */
const bodegasService = createRESTService('bodegas');

export default bodegasService;
