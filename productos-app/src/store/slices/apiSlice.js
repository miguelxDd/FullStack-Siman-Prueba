import { createApi, fetchBaseQuery } from '@reduxjs/toolkit/query/react';

export const apiSlice = createApi({
  reducerPath: 'api',
  baseQuery: fetchBaseQuery({
    baseUrl: process.env.REACT_APP_API_BASE || 'http://localhost:8080',
    prepareHeaders: (headers) => {
      try {
        const token = localStorage.getItem('token');
        if (token) {
          headers.set('Authorization', `Bearer ${token}`);
        }
      } catch (e) {
        // En entornos de test o SSR localStorage puede no existir
        console.debug('prepareHeaders: no se pudo leer token', e);
      }
      return headers;
    }
  }),
  endpoints: (builder) => ({
    crearMovimiento: builder.mutation({
      query: (body) => ({ url: '/api/inventario/movimientos', method: 'POST', body }),
    }),
    confirmarMovimiento: builder.mutation({
      query: ({ id, device }) => ({ url: `/api/inventario/movimientos/${id}/confirmar`, method: 'POST', headers: { 'X-Client-Device': device } }),
    }),
    listarExistencias: builder.query({
      query: (params) => ({ url: '/api/inventario/existencias', params }),
    }),
    listarKardex: builder.query({
      query: (params) => ({ url: '/api/inventario/kardex', params }),
    }),
    listarBodegas: builder.query({
      query: () => ({ url: '/api/catalogos/bodegas' }),
    }),
    listarUbicaciones: builder.query({
      query: () => ({ url: '/api/catalogos/ubicaciones' }),
    }),
    listarProductos: builder.query({
      query: (q) => ({ url: '/api/catalogos/productos', params: q ? { q } : undefined }),
    }),
  }),
});

export const {
  useCrearMovimientoMutation,
  useConfirmarMovimientoMutation,
  useListarExistenciasQuery,
  useListarKardexQuery,
  useListarBodegasQuery,
  useListarUbicacionesQuery,
  useListarProductosQuery,
  useLazyListarProductosQuery,
} = apiSlice;
