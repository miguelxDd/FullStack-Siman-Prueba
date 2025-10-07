import React, { useState, useEffect, useRef } from 'react';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { Toolbar } from 'primereact/toolbar';
import { Button } from 'primereact/button';
import { Calendar } from 'primereact/calendar';
import { Dropdown } from 'primereact/dropdown';
import { Dialog } from 'primereact/dialog';
import { Badge } from 'primereact/badge';
import { Card } from 'primereact/card';
import { toast } from 'react-toastify';
import asientosService from '../../services/asientosService';
import './AsientosList.css';

/**
 * Componente para listar asientos contables con filtros.
 * Filtros: fecha, origen=INVENTARIO, estado.
 * Click en fila muestra detalle (líneas debe/haber).
 */
const AsientosList = () => {
  const [asientos, setAsientos] = useState([]);
  const [loading, setLoading] = useState(false);
  const [totalRecords, setTotalRecords] = useState(0);
  
  // Filtros
  const [fechaInicio, setFechaInicio] = useState(null);
  const [fechaFin, setFechaFin] = useState(null);
  const [selectedOrigen, setSelectedOrigen] = useState('INVENTARIO'); // Por defecto INVENTARIO
  const [selectedEstado, setSelectedEstado] = useState(null);
  
  // Dialog detalle
  const [detalleDialog, setDetalleDialog] = useState(false);
  const [asientoSeleccionado, setAsientoSeleccionado] = useState(null);
  const [loadingDetalle, setLoadingDetalle] = useState(false);
  
  // Lazy loading
  const [lazyParams, setLazyParams] = useState({
    first: 0,
    rows: 10,
    page: 0,
    sortField: 'fecha',
    sortOrder: -1
  });
  
  const dt = useRef(null);
  
  const origenesOptions = [
    { label: 'Todos', value: null },
    { label: 'Inventario', value: 'INVENTARIO' },
    { label: 'Ventas', value: 'VENTAS' },
    { label: 'Compras', value: 'COMPRAS' },
    { label: 'Manual', value: 'MANUAL' }
  ];
  
  const estadosOptions = [
    { label: 'Todos', value: null },
    { label: 'Aplicado', value: 'APLICADO' },
    { label: 'Pendiente', value: 'PENDIENTE' },
    { label: 'Anulado', value: 'ANULADO' }
  ];

  useEffect(() => {
    cargarAsientos();
    // eslint-disable-next-line
  }, [lazyParams, fechaInicio, fechaFin, selectedOrigen, selectedEstado]);

  const cargarAsientos = async () => {
    setLoading(true);
    try {
      const filtros = {
        origen: selectedOrigen,
        fechaInicio: fechaInicio?.toISOString(),
        fechaFin: fechaFin?.toISOString(),
        estado: selectedEstado
      };

      const response = await asientosService.listar(lazyParams, filtros);
      
      setAsientos(response.content || []);
      setTotalRecords(response.totalElements || 0);
    } catch (error) {
      console.error('Error al cargar asientos:', error);
      toast.error('Error al cargar asientos contables');
    } finally {
      setLoading(false);
    }
  };

  const onPage = (event) => {
    setLazyParams(event);
  };

  const onSort = (event) => {
    setLazyParams(event);
  };

  const limpiarFiltros = () => {
    setFechaInicio(null);
    setFechaFin(null);
    setSelectedOrigen('INVENTARIO');
    setSelectedEstado(null);
  };

  const verDetalle = async (rowData) => {
    setLoadingDetalle(true);
    setDetalleDialog(true);
    
    try {
      const asiento = await asientosService.obtenerConDetalle(rowData.id);
      setAsientoSeleccionado(asiento);
    } catch (error) {
      console.error('Error al cargar detalle:', error);
      toast.error('Error al cargar detalle del asiento');
      setDetalleDialog(false);
    } finally {
      setLoadingDetalle(false);
    }
  };

  // Templates
  const fechaTemplate = (rowData) => {
    return new Date(rowData.fecha).toLocaleDateString('es-HN', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit'
    });
  };

  const estadoTemplate = (rowData) => {
    const estados = {
      'APLICADO': 'success',
      'PENDIENTE': 'warning',
      'ANULADO': 'danger'
    };
    
    return (
      <Badge
        value={rowData.estado}
        severity={estados[rowData.estado] || 'secondary'}
      />
    );
  };

  const origenTemplate = (rowData) => {
    const origenes = {
      'INVENTARIO': 'info',
      'VENTAS': 'success',
      'COMPRAS': 'warning',
      'MANUAL': 'secondary'
    };
    
    return (
      <Badge
        value={rowData.origen}
        severity={origenes[rowData.origen] || 'secondary'}
      />
    );
  };

  const monedaTemplate = (campo) => (rowData) => {
    const valor = rowData[campo];
    return valor ? `$${valor.toFixed(2)}` : '$0.00';
  };

  const accionesTemplate = (rowData) => {
    return (
      <Button
        icon="pi pi-eye"
        className="p-button-rounded p-button-text"
        onClick={() => verDetalle(rowData)}
        tooltip="Ver detalle"
        tooltipOptions={{ position: 'left' }}
      />
    );
  };

  const leftToolbarTemplate = () => {
    return (
      <div className="flex gap-2 align-items-center">
        <h5 className="m-0">Asientos Contables</h5>
      </div>
    );
  };

  const rightToolbarTemplate = () => {
    return (
      <div className="flex gap-2">
        <Button
          label="Limpiar Filtros"
          icon="pi pi-filter-slash"
          className="p-button-outlined"
          onClick={limpiarFiltros}
        />
      </div>
    );
  };

  const headerTemplate = () => {
    return (
      <div className="asientos-header">
        <div className="filtros-grid">
          <div className="field">
            <label htmlFor="fechaInicio">Fecha Inicio</label>
            <Calendar
              id="fechaInicio"
              value={fechaInicio}
              onChange={(e) => setFechaInicio(e.value)}
              dateFormat="dd/mm/yy"
              showIcon
              showButtonBar
              placeholder="dd/mm/aaaa"
              className="w-full"
            />
          </div>
          
          <div className="field">
            <label htmlFor="fechaFin">Fecha Fin</label>
            <Calendar
              id="fechaFin"
              value={fechaFin}
              onChange={(e) => setFechaFin(e.value)}
              dateFormat="dd/mm/yy"
              showIcon
              showButtonBar
              placeholder="dd/mm/aaaa"
              className="w-full"
            />
          </div>
          
          <div className="field">
            <label htmlFor="origen">Origen</label>
            <Dropdown
              id="origen"
              value={selectedOrigen}
              options={origenesOptions}
              onChange={(e) => setSelectedOrigen(e.value)}
              placeholder="Seleccionar origen"
              className="w-full"
            />
          </div>
          
          <div className="field">
            <label htmlFor="estado">Estado</label>
            <Dropdown
              id="estado"
              value={selectedEstado}
              options={estadosOptions}
              onChange={(e) => setSelectedEstado(e.value)}
              placeholder="Seleccionar estado"
              showClear
              className="w-full"
            />
          </div>
        </div>
      </div>
    );
  };

  const detalleDialogFooter = (
    <div>
      <Button
        label="Cerrar"
        icon="pi pi-times"
        onClick={() => {
          setDetalleDialog(false);
          setAsientoSeleccionado(null);
        }}
        className="p-button-text"
      />
    </div>
  );

  return (
    <div className="asientos-list">
      <Toolbar left={leftToolbarTemplate} right={rightToolbarTemplate} />

      <DataTable
        ref={dt}
        value={asientos}
        lazy
        paginator
        first={lazyParams.first}
        rows={lazyParams.rows}
        totalRecords={totalRecords}
        onPage={onPage}
        onSort={onSort}
        sortField={lazyParams.sortField}
        sortOrder={lazyParams.sortOrder}
        loading={loading}
        header={headerTemplate()}
        responsiveLayout="scroll"
        emptyMessage="No se encontraron asientos contables"
        paginatorTemplate="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink CurrentPageReport RowsPerPageDropdown"
        currentPageReportTemplate="Mostrando {first} a {last} de {totalRecords} asientos"
        rowsPerPageOptions={[10, 25, 50]}
        className="mt-3"
        onRowClick={(e) => verDetalle(e.data)}
        rowClassName={() => 'cursor-pointer'}
      >
        <Column
          field="numero"
          header="Número"
          sortable
          style={{ width: '120px' }}
        />
        <Column
          field="fecha"
          header="Fecha"
          body={fechaTemplate}
          sortable
          style={{ width: '120px' }}
        />
        <Column
          field="descripcion"
          header="Descripción"
          style={{ minWidth: '250px' }}
        />
        <Column
          field="origen"
          header="Origen"
          body={origenTemplate}
          style={{ width: '130px' }}
        />
        <Column
          field="estado"
          header="Estado"
          body={estadoTemplate}
          style={{ width: '120px' }}
        />
        <Column
          field="referencia"
          header="Referencia"
          style={{ width: '150px' }}
        />
        <Column
          field="totalDebe"
          header="Total Debe"
          body={monedaTemplate('totalDebe')}
          style={{ width: '130px', textAlign: 'right' }}
        />
        <Column
          field="totalHaber"
          header="Total Haber"
          body={monedaTemplate('totalHaber')}
          style={{ width: '130px', textAlign: 'right' }}
        />
        <Column
          body={accionesTemplate}
          style={{ width: '80px', textAlign: 'center' }}
        />
      </DataTable>

      {/* Dialog para ver detalle del asiento */}
      <Dialog
        visible={detalleDialog}
        style={{ width: '800px' }}
        header="Detalle del Asiento Contable"
        modal
        className="p-fluid"
        footer={detalleDialogFooter}
        onHide={() => {
          setDetalleDialog(false);
          setAsientoSeleccionado(null);
        }}
      >
        {loadingDetalle ? (
          <div className="text-center p-4">
            <i className="pi pi-spin pi-spinner" style={{ fontSize: '2rem' }} />
            <p>Cargando detalle...</p>
          </div>
        ) : asientoSeleccionado ? (
          <div className="asiento-detalle">
            <Card className="mb-3">
              <div className="grid">
                <div className="col-6">
                  <strong>Número:</strong> {asientoSeleccionado.numero}
                </div>
                <div className="col-6">
                  <strong>Fecha:</strong>{' '}
                  {new Date(asientoSeleccionado.fecha).toLocaleDateString('es-HN')}
                </div>
                <div className="col-12">
                  <strong>Descripción:</strong> {asientoSeleccionado.descripcion}
                </div>
                <div className="col-4">
                  <strong>Origen:</strong>{' '}
                  {origenTemplate(asientoSeleccionado)}
                </div>
                <div className="col-4">
                  <strong>Estado:</strong>{' '}
                  {estadoTemplate(asientoSeleccionado)}
                </div>
                <div className="col-4">
                  <strong>Referencia:</strong> {asientoSeleccionado.referencia}
                </div>
              </div>
            </Card>

            <h6 className="mb-2">Líneas del Asiento:</h6>
            <DataTable
              value={asientoSeleccionado.lineas}
              responsiveLayout="scroll"
              emptyMessage="Sin líneas"
            >
              <Column
                field="cuentaCodigo"
                header="Cuenta"
                style={{ width: '120px' }}
              />
              <Column field="cuentaNombre" header="Nombre de la Cuenta" />
              <Column field="descripcion" header="Descripción" />
              <Column
                field="debe"
                header="Debe"
                body={(row) =>
                  row.debe ? `$${row.debe.toFixed(2)}` : '—'
                }
                style={{ width: '120px', textAlign: 'right' }}
              />
              <Column
                field="haber"
                header="Haber"
                body={(row) =>
                  row.haber ? `$${row.haber.toFixed(2)}` : '—'
                }
                style={{ width: '120px', textAlign: 'right' }}
              />
            </DataTable>

            <div className="totales-grid mt-3">
              <div className="total-item">
                <span>Total Debe:</span>
                <strong className="text-blue-600">
                  ${asientoSeleccionado.totalDebe?.toFixed(2)}
                </strong>
              </div>
              <div className="total-item">
                <span>Total Haber:</span>
                <strong className="text-green-600">
                  ${asientoSeleccionado.totalHaber?.toFixed(2)}
                </strong>
              </div>
              <div className="total-item">
                <span>Diferencia:</span>
                <strong
                  className={
                    Math.abs(
                      (asientoSeleccionado.totalDebe || 0) -
                        (asientoSeleccionado.totalHaber || 0)
                    ) < 0.01
                      ? 'text-green-600'
                      : 'text-red-600'
                  }
                >
                  $
                  {Math.abs(
                    (asientoSeleccionado.totalDebe || 0) -
                      (asientoSeleccionado.totalHaber || 0)
                  ).toFixed(2)}
                </strong>
              </div>
            </div>

            {asientoSeleccionado.createdBy && (
              <div className="auditoria-info mt-3">
                <small className="text-gray-500">
                  Creado por: {asientoSeleccionado.createdBy} el{' '}
                  {new Date(asientoSeleccionado.createdAt).toLocaleString('es-HN')}
                </small>
              </div>
            )}
          </div>
        ) : null}
      </Dialog>
    </div>
  );
};

export default AsientosList;
