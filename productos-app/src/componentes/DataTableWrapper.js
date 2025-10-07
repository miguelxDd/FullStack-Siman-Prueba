import React, { useRef } from 'react';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { Button } from 'primereact/button';
import { Card } from 'primereact/card';

export default function DataTableWrapper({ value, columns }) {
  const dt = useRef(null);
  const header = (
    <div className="flex justify-content-between align-items-center">
      <h3 className="m-0">Listado</h3>
      <Button label="Exportar CSV" icon="pi pi-download" onClick={() => dt.current && dt.current.exportCSV()} />
    </div>
  );

  return (
    <Card className="shadow-1 border-round">
      <DataTable value={value} ref={dt} paginator rows={10} responsiveLayout="scroll" header={header} className="p-datatable-sm">
        {columns.map(col => <Column key={col.field} field={col.field} header={col.header} sortable />)}
      </DataTable>
    </Card>
  );
}
