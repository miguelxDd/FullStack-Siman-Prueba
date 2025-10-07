import React, { useState } from 'react';
import MovimientoDialog from '../componentes/MovimientoDialog';
import { useCrearMovimientoMutation } from '../store/slices/apiSlice';
import Swal from 'sweetalert2';
import { Card } from 'primereact/card';
import { Toolbar } from 'primereact/toolbar';
import { Button } from 'primereact/button';

export default function Entradas() {
  const [visible, setVisible] = useState(false);
  const [crear] = useCrearMovimientoMutation();

  const handleSubmit = async (data) => {
    try {
      await crear({ ...data, tipo: 'IN' }).unwrap();
      Swal.fire('Éxito', 'Movimiento creado.', 'success');
      setVisible(false);
    } catch (err) {
      Swal.fire('Error', err?.data?.mensaje || 'Error', 'error');
    }
  };

  const leftContents = (
    <React.Fragment>
      <Button label="Nuevo" icon="pi pi-plus" className="p-button-success" onClick={() => setVisible(true)} />
    </React.Fragment>
  );

  return (
    <Card className="shadow-2 border-round">
      <Toolbar left={leftContents} />
      <h2 className="mt-3 mb-3 text-xl font-semibold">Entradas</h2>
      <p className="mb-4 text-sm text-gray-600">Registra nuevos movimientos de entrada al inventario.</p>

      {/* Aquí puedes listar movimientos recientes o una tabla; por ahora mostramos el diálogo para crear nuevos */}
      <MovimientoDialog visible={visible} onHide={() => setVisible(false)} onSubmitInitial={handleSubmit} />
    </Card>
  );
}
