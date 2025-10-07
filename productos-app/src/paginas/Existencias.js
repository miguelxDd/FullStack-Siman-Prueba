import React, { useState } from 'react';
import DataTableWrapper from '../componentes/DataTableWrapper';
import { useListarExistenciasQuery } from '../store/slices/apiSlice';
import { Button } from 'primereact/button';

export default function Existencias() {
  const [page, setPage] = useState(0);
  const size = 10;

  const { data: res, isLoading } = useListarExistenciasQuery({ page, size });
  const filas = res?.content || res || [];

  const cols = [
    { field: 'productoId', header: 'Producto' },
    { field: 'bodegaId', header: 'Bodega' },
    { field: 'ubicacionId', header: 'Ubicación' },
    { field: 'qtyOnHand', header: 'Cantidad' },
  ];

  return (
    <div>
      <h2>Existencias</h2>
      <div className="mb-3">
        <Button label="Anterior" onClick={() => setPage(Math.max(0, page - 1))} disabled={page===0} className="p-button-secondary mr-2" />
        <Button label="Siguiente" onClick={() => setPage(page + 1)} className="p-button-secondary" />
      </div>
      <DataTableWrapper value={isLoading ? [] : filas} columns={cols} />
    </div>
  );
}
