import React, { useState, useEffect, useRef } from 'react';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { Toolbar } from 'primereact/toolbar';
import { Button } from 'primereact/button';
import { Dropdown } from 'primereact/dropdown';
import { Calendar } from 'primereact/calendar';
import { Dialog } from 'primereact/dialog';
import { Card } from 'primereact/card';
import { Badge } from 'primereact/badge';
import { toast } from 'react-toastify';
import kardexService from '../../services/kardexService';
import productosService from '../../services/productosService';
import bodegasService from '../../services/bodegasService';
import asientosService from '../../services/asientosService';
import './KardexList.css';

/**
 * Componente para consultar el Kardex (histórico de movimientos).
 * Muestra fecha, tipo, entradas/salidas, saldos y permite ver asientos contables.
 */
const KardexList = () => {
  const [movimientos, setMovimientos] = useState([]);
  const [loading, setLoading] = useState(false);
  const [totalRecords, setTotalRecords] = useState(0);
  const [productos, setProductos] = useState([]);
  const [bodegas, setBodegas] = useState([]);
  
  // Filtros
  const [selectedProducto, setSelectedProducto] = useState(null);
  const [selectedBodega, setSelectedBodega] = useState(null);
  const [fechaInicio, setFechaInicio] = useState(null);
  const [fechaFin, setFechaFin] = useState(null);
  
  // Saldos finales
  const [saldoFinalCantidad, setSaldoFinalCantidad] = useState(null);
  const [saldoFinalValor, setSaldoFinalValor] = useState(null);
  const [costoPromedioFinal, setCostoPromedioFinal] = useState(null);
  
  // Modal asiento contable
  const [asientoDialog, setAsientoDialog] = useState(false);
  const [asientoSeleccionado, setAsientoSeleccionado] = useState(null);
  const [loadingAsiento, setLoadingAsiento] = useState(false);
  
  // Lazy loading
  const [lazyParams, setLazyParams] = useState({
    first: 0,
    rows: 10,
    page: 0
  });
  
  const dt = useRef(null);

  useEffect(() => {
    cargarProductos();
    cargarBodegas();
  }, []);

  useEffect(() => {
    cargarKardex();
    // eslint-disable-next-line
  }, [lazyParams, selectedProducto, selectedBodega, fechaInicio, fechaFin]);

  const cargarProductos = async () => {
    try {
      const response = await productosService.listar({ first: 0, rows: 1000 });
      setProductos(response.content || []);
    } catch (error) {
      console.error('Error al cargar productos:', error);
    }
  };

  const cargarBodegas = async () => {
    try {
      const response = await bodegasService.listar({ first: 0, rows: 1000 });
      setBodegas(response.content || []);
    } catch (error) {
      console.error('Error al cargar bodegas:', error);
    }
  };

  const cargarKardex = async () => {
    setLoading(true);
    try {
      const filtros = {
        productoId: selectedProducto?.id,
        bodegaId: selectedBodega?.id,
        fechaInicio: fechaInicio?.toISOString(),
        fechaFin: fechaFin?.toISOString()
      };

      const response = await kardexService.consultarKardex(lazyParams, filtros);
      
      setMovimientos(response.movimientos || []);
      setTotalRecords(response.movimientos?.length || 0);
      setSaldoFinalCantidad(response.saldoFinalCantidad);
      setSaldoFinalValor(response.saldoFinalValor);
      setCostoPromedioFinal(response.costoPromedioFinal);
    } catch (error) {
      console.error('Error al cargar kardex:', error);
      toast.error('Error al cargar kardex');
    } finally {
      setLoading(false);
    }
  };

  const onPage = (event) => {
    setLazyParams(event);
  };

  const limpiarFiltros = () => {
    setSelectedProducto(null);
    setSelectedBodega(null);
    setFechaInicio(null);
    setFechaFin(null);
  };

  const exportarCSV = async () => {
    try {
      const filtros = {
        productoId: selectedProducto?.id,
        bodegaId: selectedBodega?.id,
        fechaInicio: fechaInicio?.toISOString(),
        fechaFin: fechaFin?.toISOString()
      };
      
      await kardexService.exportarCSV(filtros);
      toast.success('Kardex exportado exitosamente');
    } catch (error) {
      toast.error('Error al exportar kardex');
    }
  };

  const verAsiento = async (rowData) => {
    if (!rowData.asientoContableId) {
      toast.info('Este movimiento no tiene asiento contable asociado');
      return;
    }

    setLoadingAsiento(true);
    setAsientoDialog(true);
    
    try {
      const asiento = await asientosService.obtenerConDetalle(rowData.asientoContableId);
      setAsientoSeleccionado(asiento);
    } catch (error) {
      console.error('Error al cargar asiento:', error);
      toast.error('Error al cargar asiento contable');
      setAsientoDialog(false);
    } finally {
      setLoadingAsiento(false);
    }
  };

  // Templates
  const fechaTemplate = (rowData) => {
    return new Date(rowData.fecha).toLocaleString('es-HN', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit'
    });
  };

  const tipoTemplate = (rowData) => {
    const tipos = {
      'EXISTENCIA_INICIAL': { severity: 'info', label: 'Inicial' },
      'ENTRADA': { severity: 'success', label: 'Entrada' },
      'SALIDA': { severity: 'danger', label: 'Salida' },
      'TRANSFERENCIA_OUT': { severity: 'warning', label: 'Transfer OUT' },
      'TRANSFERENCIA_IN': { severity: 'success', label: 'Transfer IN' }
    };
    
    const tipo = tipos[rowData.tipoMovimiento] || { severity: 'secondary', label: rowData.tipoMovimiento };
    
    return <Badge value={tipo.label} severity={tipo.severity} />;
  };

  const cantidadTemplate = (campo) => (rowData) => {
    const valor = rowData[campo];
    return valor ? valor.toFixed(2) : '—';
  };

  const monedaTemplate = (campo) => (rowData) => {
    const valor = rowData[campo];
    return valor ? `$${valor.toFixed(2)}` : '—';
  };

  const asientoTemplate = (rowData) => {
    if (!rowData.asientoContableId) {
      return <span className="text-gray-400">Sin asiento</span>;
    }
    
    return (
      <Button
        label={rowData.numeroAsiento || 'Ver Asiento'}
        icon="pi pi-file"
        className="p-button-text p-button-sm"
        onClick={() => verAsiento(rowData)}
      />
    );
  };

  const leftToolbarTemplate = () => {
    return (
      <div className="flex gap-2 align-items-center">
        <h5 className="m-0">Kardex</h5>
      </div>
    );
  };

  const rightToolbarTemplate = () => {
    return (
      <div className="flex gap-2">
        <Button
          label="Limpiar"
          icon="pi pi-filter-slash"
          className="p-button-outlined"
          onClick={limpiarFiltros}
        />
        <Button
          label="Exportar CSV"
          icon="pi pi-download"
          className="p-button-success"
          onClick={exportarCSV}
        />
      </div>
    );
  };

  const headerTemplate = () => {
    return (
      <div className="kardex-header">
        <div className="filtros-grid">
          <div className="field">
            <label htmlFor="producto">Producto</label>
            <Dropdown
              id="producto"
              value={selectedProducto}
              options={productos}
              onChange={(e) => setSelectedProducto(e.value)}
              optionLabel="nombre"
              placeholder="Seleccionar producto"
              filter
              showClear
              className="w-full"
            />
          </div>
          
          <div className="field">
            <label htmlFor="bodega">Bodega</label>
            <Dropdown
              id="bodega"
              value={selectedBodega}
              options={bodegas}
              onChange={(e) => setSelectedBodega(e.value)}
              optionLabel="nombre"
              placeholder="Seleccionar bodega"
              filter
              showClear
              className="w-full"
            />
          </div>
          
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
        </div>

        {(saldoFinalCantidad !== null || saldoFinalValor !== null) && (
          <div className="saldos-finales">
            <Card className="mt-3">
              <div className="flex gap-4 justify-content-around">
                <div className="text-center">
                  <span className="text-gray-500 text-sm">Saldo Final Cantidad</span>
                  <div className="text-2xl font-bold text-blue-600">
                    {saldoFinalCantidad?.toFixed(2) || '0.00'}
                  </div>
                </div>
                <div className="text-center">
                  <span className="text-gray-500 text-sm">Saldo Final Valor</span>
                  <div className="text-2xl font-bold text-green-600">
                    ${saldoFinalValor?.toFixed(2) || '0.00'}
                  </div>
                </div>
                <div className="text-center">
                  <span className="text-gray-500 text-sm">Costo Promedio</span>
                  <div className="text-2xl font-bold text-purple-600">
                    ${costoPromedioFinal?.toFixed(2) || '0.00'}
                  </div>
                </div>
              </div>
            </Card>
          </div>
        )}
      </div>
    );
  };

  const asientoDialogFooter = (
    <div>
      <Button
        label="Cerrar"
        icon="pi pi-times"
        onClick={() => {
          setAsientoDialog(false);
          setAsientoSeleccionado(null);
        }}
        className="p-button-text"
      />
    </div>
  );

  return (
    <div className="kardex-list">
      <Toolbar left={leftToolbarTemplate} right={rightToolbarTemplate} />

      <DataTable
        ref={dt}
        value={movimientos}
        lazy
        paginator
        first={lazyParams.first}
        rows={lazyParams.rows}
        totalRecords={totalRecords}
        onPage={onPage}
        loading={loading}
        header={headerTemplate()}
        responsiveLayout="scroll"
        emptyMessage="No se encontraron movimientos"
        paginatorTemplate="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink CurrentPageReport RowsPerPageDropdown"
        currentPageReportTemplate="Mostrando {first} a {last} de {totalRecords} movimientos"
        rowsPerPageOptions={[10, 25, 50]}
        className="mt-3"
      >
        <Column field="fecha" header="Fecha" body={fechaTemplate} style={{ width: '150px' }} />
        <Column field="tipoMovimiento" header="Tipo" body={tipoTemplate} style={{ width: '120px' }} />
        <Column field="referencia" header="Referencia" style={{ width: '150px' }} />
        <Column field="entradaCantidad" header="Entrada" body={cantidadTemplate('entradaCantidad')} style={{ width: '100px', textAlign: 'right' }} />
        <Column field="salidaCantidad" header="Salida" body={cantidadTemplate('salidaCantidad')} style={{ width: '100px', textAlign: 'right' }} />
        <Column field="costoUnitario" header="Costo Unit." body={monedaTemplate('costoUnitario')} style={{ width: '120px', textAlign: 'right' }} />
        <Column field="saldoCantidad" header="Saldo Cant." body={cantidadTemplate('saldoCantidad')} style={{ width: '120px', textAlign: 'right' }} />
        <Column field="saldoValor" header="Saldo Valor" body={monedaTemplate('saldoValor')} style={{ width: '130px', textAlign: 'right' }} />
        <Column header="Asiento" body={asientoTemplate} style={{ width: '150px' }} />
      </DataTable>

      {/* Dialog para ver asiento contable */}
      <Dialog
        visible={asientoDialog}
        style={{ width: '700px' }}
        header="Asiento Contable"
        modal
        className="p-fluid"
        footer={asientoDialogFooter}
        onHide={() => {
          setAsientoDialog(false);
          setAsientoSeleccionado(null);
        }}
      >
        {loadingAsiento ? (
          <div className="text-center p-4">
            <i className="pi pi-spin pi-spinner" style={{ fontSize: '2rem' }} />
            <p>Cargando asiento...</p>
          </div>
        ) : asientoSeleccionado ? (
          <div className="asiento-detalle">
            <div className="grid">
              <div className="col-6">
                <strong>Número:</strong> {asientoSeleccionado.numero}
              </div>
              <div className="col-6">
                <strong>Fecha:</strong> {new Date(asientoSeleccionado.fecha).toLocaleDateString('es-HN')}
              </div>
              <div className="col-12">
                <strong>Descripción:</strong> {asientoSeleccionado.descripcion}
              </div>
              <div className="col-6">
                <strong>Origen:</strong> {asientoSeleccionado.origen}
              </div>
              <div className="col-6">
                <strong>Estado:</strong>{' '}
                <Badge
                  value={asientoSeleccionado.estado}
                  severity={asientoSeleccionado.estado === 'APLICADO' ? 'success' : 'warning'}
                />
              </div>
            </div>

            <h6 className="mt-4 mb-2">Líneas del Asiento:</h6>
            <DataTable value={asientoSeleccionado.lineas} responsiveLayout="scroll">
              <Column field="cuentaCodigo" header="Cuenta" style={{ width: '120px' }} />
              <Column field="cuentaNombre" header="Nombre" />
              <Column
                field="debe"
                header="Debe"
                body={(row) => row.debe ? `$${row.debe.toFixed(2)}` : '—'}
                style={{ width: '120px', textAlign: 'right' }}
              />
              <Column
                field="haber"
                header="Haber"
                body={(row) => row.haber ? `$${row.haber.toFixed(2)}` : '—'}
                style={{ width: '120px', textAlign: 'right' }}
              />
            </DataTable>

            <div className="grid mt-3">
              <div className="col-6 text-right">
                <strong>Total Debe:</strong>
              </div>
              <div className="col-6 text-right">
                <strong className="text-blue-600">${asientoSeleccionado.totalDebe?.toFixed(2)}</strong>
              </div>
              <div className="col-6 text-right">
                <strong>Total Haber:</strong>
              </div>
              <div className="col-6 text-right">
                <strong className="text-green-600">${asientoSeleccionado.totalHaber?.toFixed(2)}</strong>
              </div>
            </div>
          </div>
        ) : null}
      </Dialog>
    </div>
  );
};

export default KardexList;
