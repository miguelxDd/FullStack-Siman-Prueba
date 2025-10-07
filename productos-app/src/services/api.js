import axios from 'axios';
import { toast } from 'react-toastify';

/**
 * Configuración centralizada de Axios con:
 * - Interceptor Authorization Bearer
 * - Refresh token automático ante 401
 * - Mapeo RFC7807 ProblemDetails a toasts
 */

const api = axios.create({
    baseURL: process.env.REACT_APP_API_URL || 'http://localhost:8080/api',
    timeout: 30000,
    headers: {
        'Content-Type': 'application/json'
    }
});

// Flag para evitar múltiples refreshes simultáneos
let isRefreshing = false;
let failedQueue = [];
let hasShownSessionExpiredToast = false;

const processQueue = (error, token = null) => {
    failedQueue.forEach(prom => {
        if (error) {
            prom.reject(error);
        } else {
            prom.resolve(token);
        }
    });
    
    failedQueue = [];
};

/**
 * Interceptor REQUEST: Agrega Authorization Bearer
 */
api.interceptors.request.use(
    config => {
        const token = localStorage.getItem('token');
        
        if (token) {
            config.headers.Authorization = `Bearer ${token}`;
            console.debug('✅ [SERVICES-API] Token añadido a:', config.url);
        } else {
            console.warn('🟡 [SERVICES-API] No hay token en localStorage para:', config.url);
        }
        
        return config;
    },
    error => {
        return Promise.reject(error);
    }
);

/**
 * Interceptor RESPONSE: 
 * - Maneja 401/403 con refresh token automático (1 reintento)
 * - Mapea RFC7807 ProblemDetails a toasts
 */
api.interceptors.response.use(
    response => {
        return response;
    },
    async error => {
        const originalRequest = error.config;
        
        // Si es 401 o 403 y no es el endpoint de login o refresh
        if ((error.response?.status === 401 || error.response?.status === 403) && !originalRequest._retry && !originalRequest.url.includes('/auth/login') && !originalRequest.url.includes('/auth/refresh')) {
            console.debug('🔒 [SERVICES-API] Detectado', error.response?.status, 'en', originalRequest.url);
            
            if (isRefreshing) {
                // Si ya se está refresheando, poner en cola
                return new Promise((resolve, reject) => {
                    failedQueue.push({ resolve, reject });
                }).then(token => {
                    originalRequest.headers.Authorization = `Bearer ${token}`;
                    return api(originalRequest);
                }).catch(err => {
                    return Promise.reject(err);
                });
            }
            
            originalRequest._retry = true;
            isRefreshing = true;
            
            const refreshToken = localStorage.getItem('refreshToken');
            
            if (!refreshToken) {
                // No hay refresh token, logout
                console.warn('⚠️ [SERVICES-API] No hay refreshToken disponible');
                handleLogout();
                return Promise.reject(error);
            }
            
            console.debug('🔄 [SERVICES-API] Intentando refrescar token...');
            console.debug('🔄 [SERVICES-API] RefreshToken (primeros 20 chars):', refreshToken.substring(0, 20) + '...');
            
            try {
                // Llamar endpoint de refresh (refreshToken como query parameter)
                // NOTA: El endpoint /auth está en la raíz, no en /api
                const baseUrl = process.env.REACT_APP_API_URL || 'http://localhost:8080/api';
                const refreshUrl = `${baseUrl.replace('/api', '')}/auth/refresh?refreshToken=${refreshToken}`;
                console.debug('🔄 [SERVICES-API] URL de refresh:', refreshUrl);
                
                const response = await axios.post(refreshUrl);
                
                const { token: newToken } = response.data;
                
                if (!newToken) {
                    console.error('❌ [SERVICES-API] No se recibió nuevo token en la respuesta');
                    throw new Error('No se recibió token en la respuesta del servidor');
                }
                
                localStorage.setItem('token', newToken);
                console.debug('✅ [SERVICES-API] Token refrescado exitosamente');
                console.debug('✅ [SERVICES-API] Nuevo token (primeros 20 chars):', newToken.substring(0, 20) + '...');
                
                // Actualizar header del request original
                originalRequest.headers.Authorization = `Bearer ${newToken}`;
                
                processQueue(null, newToken);
                
                return api(originalRequest);
                
            } catch (refreshError) {
                console.error('❌ [SERVICES-API] Error al refrescar token:', {
                    status: refreshError.response?.status,
                    statusText: refreshError.response?.statusText,
                    data: refreshError.response?.data,
                    message: refreshError.message
                });
                
                // Si el refresh token es inválido o expiró, mostrar mensaje específico
                if (refreshError.response?.status === 403) {
                    console.error('❌ [SERVICES-API] El refresh token es inválido o expiró. Mensaje del servidor:', refreshError.response?.data);
                }
                
                processQueue(refreshError, null);
                handleLogout();
                return Promise.reject(refreshError);
            } finally {
                isRefreshing = false;
            }
        }
        
        // Mapear RFC7807 ProblemDetails a toast
        if (error.response?.data) {
            handleProblemDetails(error.response.data);
        } else if (error.request) {
            toast.error('Error de red: No se pudo conectar con el servidor');
        } else {
            toast.error('Error inesperado: ' + error.message);
        }
        
        return Promise.reject(error);
    }
);

/**
 * Mapea RFC7807 ProblemDetails a notificaciones toast
 */
const handleProblemDetails = (problemDetail) => {
    const { title, detail, status, violations, details } = problemDetail;
    
    // Tipo de toast según status
    const toastType = status >= 500 ? 'error' : status >= 400 ? 'warn' : 'info';
    
    // Construir mensaje
    let message = title || 'Error';
    
    if (detail) {
        message = detail;
    }
    
    // Si hay violations (Bean Validation)
    if (violations && Object.keys(violations).length > 0) {
        const violationsList = Object.entries(violations)
            .map(([field, msg]) => `• ${field}: ${msg}`)
            .join('\n');
        
        message = `${title || 'Errores de validación'}:\n${violationsList}`;
        
        toast[toastType](
            <div>
                <strong>{title || 'Errores de validación'}</strong>
                <ul style={{ marginTop: '8px', paddingLeft: '20px' }}>
                    {Object.entries(violations).map(([field, msg]) => (
                        <li key={field}><strong>{field}:</strong> {msg}</li>
                    ))}
                </ul>
            </div>,
            { autoClose: 6000 }
        );
        return;
    }
    
    // Si hay details adicionales
    if (details && typeof details === 'object') {
        const detailsList = Object.entries(details)
            .map(([key, value]) => `• ${key}: ${value}`)
            .join('\n');
        
        message = `${message}\n\nDetalles:\n${detailsList}`;
    }
    
    // Mostrar toast
    toast[toastType](message, {
        autoClose: status >= 500 ? false : 5000
    });
};

/**
 * Logout y limpieza
 */
const handleLogout = () => {
    // Evitar mostrar el toast múltiples veces
    if (hasShownSessionExpiredToast) {
        return;
    }
    
    hasShownSessionExpiredToast = true;
    
    localStorage.removeItem('token');
    localStorage.removeItem('refreshToken');
    localStorage.removeItem('user');
    
    toast.info('Sesión expirada. Por favor, inicia sesión nuevamente.');
    
    // Redirigir a login
    setTimeout(() => {
        window.location.href = '/login';
    }, 1500);
};

/**
 * Serializador de filtros PrimeReact DataTable → Backend Spring
 * 
 * Convierte:
 * {
 *   first: 0,
 *   rows: 10,
 *   sortField: 'nombre',
 *   sortOrder: 1,
 *   filters: { nombre: { value: 'ABC', matchMode: 'contains' } },
 *   globalFilter: 'busqueda'
 * }
 * 
 * A:
 * {
 *   page: 0,
 *   size: 10,
 *   sort: 'nombre',
 *   order: 'asc',
 *   filters: [{ field: 'nombre', matchMode: 'contains', value: 'ABC' }],
 *   globalFilter: 'busqueda',
 *   includeDeleted: false
 * }
 */
export const serializeLazyParams = (lazyParams, includeDeleted = false) => {
    const { first = 0, rows = 10, sortField, sortOrder = 1, filters = {}, globalFilter } = lazyParams;
    
    // Page (Spring usa 0-indexed)
    const page = Math.floor(first / rows);
    
    // Sort
    const sort = sortField || 'id';
    const order = sortOrder === 1 ? 'asc' : 'desc';
    
    // Filters
    const filtersArray = Object.entries(filters)
        .filter(([_, filterMeta]) => filterMeta.value !== null && filterMeta.value !== undefined && filterMeta.value !== '')
        .map(([field, filterMeta]) => ({
            field,
            matchMode: filterMeta.matchMode || 'contains',
            value: filterMeta.value
        }));
    
    return {
        page,
        size: rows,
        sort,
        order,
        filters: filtersArray,
        globalFilter: globalFilter || null,
        includeDeleted
    };
};

/**
 * Servicios REST genéricos
 */
export const createRESTService = (resource) => {
    return {
        /**
         * Listar con paginación, ordenamiento y filtros
         */
        list: async (lazyParams = {}, includeDeleted = false) => {
            const params = serializeLazyParams(lazyParams, includeDeleted);
            
            const response = await api.get(`/${resource}`, { params });
            return response.data; // Spring Page<T>: { content: [], totalElements, totalPages, ... }
        },
        
        /**
         * Obtener por ID
         */
        getById: async (id) => {
            const response = await api.get(`/${resource}/${id}`);
            return response.data;
        },
        
        /**
         * Crear
         */
        create: async (data) => {
            const response = await api.post(`/${resource}`, data);
            toast.success('Registro creado exitosamente');
            return response.data;
        },
        
        /**
         * Actualizar
         */
        update: async (id, data) => {
            const response = await api.put(`/${resource}/${id}`, data);
            toast.success('Registro actualizado exitosamente');
            return response.data;
        },
        
        /**
         * Soft delete
         */
        softDelete: async (id) => {
            await api.delete(`/${resource}/${id}`);
            toast.success('Registro eliminado exitosamente');
        },
        
        /**
         * Restaurar
         */
        restore: async (id) => {
            await api.post(`/${resource}/${id}/restore`);
            toast.success('Registro restaurado exitosamente');
        },
        
        /**
         * Exportar CSV (si el backend lo soporta)
         */
        exportCSV: async (lazyParams = {}, includeDeleted = false) => {
            const params = serializeLazyParams(lazyParams, includeDeleted);
            
            const response = await api.get(`/${resource}/export/csv`, {
                params,
                responseType: 'blob'
            });
            
            // Descargar archivo
            const url = window.URL.createObjectURL(new Blob([response.data]));
            const link = document.createElement('a');
            link.href = url;
            link.setAttribute('download', `${resource}_${new Date().toISOString().split('T')[0]}.csv`);
            document.body.appendChild(link);
            link.click();
            link.remove();
            
            toast.success('Exportación completada');
        }
    };
};

export default api;
