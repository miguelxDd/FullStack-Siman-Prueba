import React, { useState } from 'react';
import DataTableWrapper from '../componentes/DataTableWrapper';
import { useListarKardexQuery } from '../store/slices/apiSlice';
import { Button } from 'primereact/button';

export default function Kardex() {
  const [page, setPage] = useState(0);
  const size = 10;

  const { data: res, isLoading } = useListarKardexQuery({ page, size });
  const filas = res?.content || res || [];

  const cols = [
    { field: 'ocurridoEn', header: 'Fecha' },
    { field: 'docRef', header: 'DocRef' },
    { field: 'usuarioId', header: 'Usuario' },
    { field: 'productoId', header: 'Producto' },
    { field: 'cambio', header: 'Cambio' },
    { field: 'qtyBefore', header: 'Antes' },
    { field: 'qtyAfter', header: 'Después' },
  ];

  return (
    <div>
      <h2>Kardex</h2>
      <div className="mb-3">
        <Button label="Anterior" onClick={() => setPage(Math.max(0, page - 1))} disabled={page===0} className="p-button-secondary mr-2" />
        <Button label="Siguiente" onClick={() => setPage(page + 1)} className="p-button-secondary" />
      </div>
      <DataTableWrapper value={isLoading ? [] : filas} columns={cols} />
    </div>
  );
}
