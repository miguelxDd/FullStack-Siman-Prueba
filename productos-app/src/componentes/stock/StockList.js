import React, { useState, useEffect, useRef } from 'react';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { Button } from 'primereact/button';
import { Toolbar } from 'primereact/toolbar';
import { Dialog } from 'primereact/dialog';
import { InputText } from 'primereact/inputtext';
import { InputNumber } from 'primereact/inputnumber';
import { Badge } from 'primereact/badge';
import { Toast } from 'primereact/toast';
import { Dropdown } from 'primereact/dropdown';
import { useForm, Controller } from 'react-hook-form';
import stockService from '../../services/stockService';
import productosService from '../../services/productosService';
import bodegasService from '../../services/bodegasService';
import './StockList.css';

/**
 * Módulo de Stock por Bodega
 * 
 * Features:
 * - DataTable con Producto, Bodega, Stock Actual, Punto de Reorden
 * - Badge de alerta cuando stock < punto de reorden
 * - Filtros por rango de stock (min/max)
 * - Filtro "Solo alertas"
 * - Acción "Asignar producto a bodega"
 * - Exportar CSV
 */
const StockList = () => {
    const [stocks, setStocks] = useState([]);
    const [totalRecords, setTotalRecords] = useState(0);
    const [loading, setLoading] = useState(false);
    const [globalFilter, setGlobalFilter] = useState('');
    const [asignarDialog, setAsignarDialog] = useState(false);
    const [productos, setProductos] = useState([]);
    const [bodegas, setBodegas] = useState([]);
    
    // Filtros de rango
    const [stockMin, setStockMin] = useState(null);
    const [stockMax, setStockMax] = useState(null);
    const [soloAlertas, setSoloAlertas] = useState(false);
    
    const toast = useRef(null);
    const dt = useRef(null);
    
    const [lazyParams, setLazyParams] = useState({
        first: 0,
        rows: 10,
        page: 0,
        sortField: 'id',
        sortOrder: 1,
        filters: {}
    });
    
    const { control, handleSubmit, reset, formState: { errors } } = useForm({
        defaultValues: {
            productoId: null,
            bodegaId: null,
            puntoReorden: 10
        }
    });
    
    /**
     * Cargar stock
     */
    const loadStock = async () => {
        setLoading(true);
        
        try {
            const response = await stockService.listarConRangos(lazyParams, {
                stockMin,
                stockMax,
                soloAlertas
            });
            
            setStocks(response.content || []);
            setTotalRecords(response.totalElements || 0);
            
        } catch (error) {
            console.error('Error cargando stock:', error);
            toast.current?.show({
                severity: 'error',
                summary: 'Error',
                detail: 'No se pudo cargar el stock',
                life: 3000
            });
        } finally {
            setLoading(false);
        }
    };
    
    /**
     * Cargar catálogos para dropdowns
     */
    const loadCatalogos = async () => {
        try {
            const [productosRes, bodegasRes] = await Promise.all([
                productosService.list({ first: 0, rows: 1000 }, false),
                bodegasService.list({ first: 0, rows: 1000 }, false)
            ]);
            
            setProductos(productosRes.content || []);
            setBodegas(bodegasRes.content || []);
            
        } catch (error) {
            console.error('Error cargando catálogos:', error);
        }
    };
    
    useEffect(() => {
        loadStock();
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [lazyParams, stockMin, stockMax, soloAlertas]);
    
    useEffect(() => {
        loadCatalogos();
    }, []);
    
    const onPage = (event) => {
        setLazyParams(event);
    };
    
    const onSort = (event) => {
        setLazyParams(event);
    };
    
    const onFilter = (event) => {
        event.first = 0;
        setLazyParams(event);
    };
    
    const onGlobalFilterChange = (e) => {
        const value = e.target.value;
        setGlobalFilter(value);
        
        const _lazyParams = { ...lazyParams };
        _lazyParams.globalFilter = value;
        _lazyParams.first = 0;
        
        setLazyParams(_lazyParams);
    };
    
    const openAsignarDialog = () => {
        reset({
            productoId: null,
            bodegaId: null,
            puntoReorden: 10
        });
        setAsignarDialog(true);
    };
    
    const asignarProducto = async (data) => {
        try {
            await stockService.asignarProducto(data);
            
            setAsignarDialog(false);
            reset();
            loadStock();
            
            toast.current?.show({
                severity: 'success',
                summary: 'Éxito',
                detail: 'Producto asignado a bodega exitosamente',
                life: 3000
            });
            
        } catch (error) {
            console.error('Error asignando producto:', error);
        }
    };
    
    const exportCSV = () => {
        dt.current.exportCSV();
    };
    
    const leftToolbarTemplate = () => {
        return (
            <div className="flex flex-wrap gap-2 align-items-center">
                <Button
                    label="Asignar Producto"
                    icon="pi pi-plus"
                    className="p-button-success"
                    onClick={openAsignarDialog}
                    aria-label="Asignar producto a bodega"
                />
                
                <div className="flex gap-2 ml-3">
                    <div className="field">
                        <label htmlFor="stockMin" className="mr-2">Stock Min:</label>
                        <InputNumber
                            id="stockMin"
                            value={stockMin}
                            onValueChange={(e) => setStockMin(e.value)}
                            placeholder="0"
                            style={{ width: '100px' }}
                            min={0}
                        />
                    </div>
                    
                    <div className="field">
                        <label htmlFor="stockMax" className="mr-2">Stock Max:</label>
                        <InputNumber
                            id="stockMax"
                            value={stockMax}
                            onValueChange={(e) => setStockMax(e.value)}
                            placeholder="1000"
                            style={{ width: '100px' }}
                            min={0}
                        />
                    </div>
                    
                    <div className="field flex align-items-center">
                        <label htmlFor="soloAlertas" className="mr-2">Solo alertas:</label>
                        <input
                            id="soloAlertas"
                            type="checkbox"
                            checked={soloAlertas}
                            onChange={(e) => setSoloAlertas(e.target.checked)}
                        />
                    </div>
                </div>
            </div>
        );
    };
    
    const rightToolbarTemplate = () => {
        return (
            <Button
                label="Exportar CSV"
                icon="pi pi-upload"
                className="p-button-help"
                onClick={exportCSV}
                aria-label="Exportar stock a CSV"
            />
        );
    };
    
    const header = (
        <div className="flex justify-content-between align-items-center">
            <h3 className="m-0">Stock por Bodega</h3>
            <span className="p-input-icon-left">
                <i className="pi pi-search" />
                <InputText
                    type="search"
                    value={globalFilter}
                    onChange={onGlobalFilterChange}
                    placeholder="Buscar..."
                    aria-label="Buscar stock"
                />
            </span>
        </div>
    );
    
    /**
     * Badge de alerta: rojo si stock < punto de reorden
     */
    const stockBodyTemplate = (rowData) => {
        const critico = rowData.stockActual < rowData.puntoReorden;
        
        return (
            <div className="flex align-items-center gap-2">
                <span>{rowData.stockActual.toFixed(2)}</span>
                {critico && (
                    <Badge value="¡ALERTA!" severity="danger" />
                )}
            </div>
        );
    };
    
    const puntoReordenBodyTemplate = (rowData) => {
        return <span>{rowData.puntoReorden.toFixed(2)}</span>;
    };
    
    const costoPromedioBodyTemplate = (rowData) => {
        if (!rowData.costoPromedio) return '-';
        return `$${rowData.costoPromedio.toFixed(2)}`;
    };
    
    const asignarDialogFooter = (
        <div>
            <Button
                label="Cancelar"
                icon="pi pi-times"
                className="p-button-text"
                onClick={() => {
                    setAsignarDialog(false);
                    reset();
                }}
            />
            <Button
                label="Asignar"
                icon="pi pi-check"
                onClick={handleSubmit(asignarProducto)}
            />
        </div>
    );
    
    return (
        <div className="stock-container">
            <Toast ref={toast} />
            
            <div className="card">
                <Toolbar
                    className="mb-4"
                    left={leftToolbarTemplate}
                    right={rightToolbarTemplate}
                />
                
                <DataTable
                    ref={dt}
                    value={stocks}
                    lazy
                    paginator
                    rows={lazyParams.rows}
                    totalRecords={totalRecords}
                    loading={loading}
                    first={lazyParams.first}
                    onPage={onPage}
                    onSort={onSort}
                    sortField={lazyParams.sortField}
                    sortOrder={lazyParams.sortOrder}
                    onFilter={onFilter}
                    filters={lazyParams.filters}
                    header={header}
                    dataKey="id"
                    responsiveLayout="scroll"
                    emptyMessage="No se encontró stock"
                    className="datatable-stock"
                    rowsPerPageOptions={[5, 10, 25, 50]}
                    paginatorTemplate="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink CurrentPageReport RowsPerPageDropdown"
                    currentPageReportTemplate="Mostrando {first} a {last} de {totalRecords} registros"
                >
                    <Column
                        field="producto.codigo"
                        header="Producto - Código"
                        sortable
                        filter
                        filterPlaceholder="Buscar código"
                        style={{ minWidth: '150px' }}
                    />
                    <Column
                        field="producto.nombre"
                        header="Producto - Nombre"
                        sortable
                        filter
                        filterPlaceholder="Buscar nombre"
                        style={{ minWidth: '250px' }}
                    />
                    <Column
                        field="bodega.codigo"
                        header="Bodega - Código"
                        sortable
                        filter
                        filterPlaceholder="Buscar bodega"
                        style={{ minWidth: '150px' }}
                    />
                    <Column
                        field="bodega.nombre"
                        header="Bodega - Nombre"
                        sortable
                        filter
                        filterPlaceholder="Buscar bodega"
                        style={{ minWidth: '200px' }}
                    />
                    <Column
                        field="stockActual"
                        header="Stock Actual"
                        body={stockBodyTemplate}
                        sortable
                        style={{ minWidth: '150px' }}
                    />
                    <Column
                        field="puntoReorden"
                        header="Punto de Reorden"
                        body={puntoReordenBodyTemplate}
                        sortable
                        style={{ minWidth: '150px' }}
                    />
                    <Column
                        field="costoPromedio"
                        header="Costo Promedio"
                        body={costoPromedioBodyTemplate}
                        sortable
                        style={{ minWidth: '150px' }}
                    />
                </DataTable>
            </div>
            
            <Dialog
                visible={asignarDialog}
                style={{ width: '500px' }}
                header="Asignar Producto a Bodega"
                modal
                className="p-fluid"
                footer={asignarDialogFooter}
                onHide={() => {
                    setAsignarDialog(false);
                    reset();
                }}
            >
                <form>
                    <div className="field">
                        <label htmlFor="productoId" className="font-bold">
                            Producto <span className="text-red-500">*</span>
                        </label>
                        <Controller
                            name="productoId"
                            control={control}
                            rules={{ required: 'El producto es obligatorio' }}
                            render={({ field }) => (
                                <Dropdown
                                    id="productoId"
                                    {...field}
                                    options={productos}
                                    optionLabel={(option) => `${option.codigo} - ${option.nombre}`}
                                    optionValue="id"
                                    placeholder="Seleccione un producto"
                                    filter
                                    className={errors.productoId ? 'p-invalid' : ''}
                                />
                            )}
                        />
                        {errors.productoId && (
                            <small className="p-error">
                                {errors.productoId.message}
                            </small>
                        )}
                    </div>
                    
                    <div className="field">
                        <label htmlFor="bodegaId" className="font-bold">
                            Bodega <span className="text-red-500">*</span>
                        </label>
                        <Controller
                            name="bodegaId"
                            control={control}
                            rules={{ required: 'La bodega es obligatoria' }}
                            render={({ field }) => (
                                <Dropdown
                                    id="bodegaId"
                                    {...field}
                                    options={bodegas}
                                    optionLabel={(option) => `${option.codigo} - ${option.nombre}`}
                                    optionValue="id"
                                    placeholder="Seleccione una bodega"
                                    filter
                                    className={errors.bodegaId ? 'p-invalid' : ''}
                                />
                            )}
                        />
                        {errors.bodegaId && (
                            <small className="p-error">
                                {errors.bodegaId.message}
                            </small>
                        )}
                    </div>
                    
                    <div className="field">
                        <label htmlFor="puntoReorden" className="font-bold">
                            Punto de Reorden <span className="text-red-500">*</span>
                        </label>
                        <Controller
                            name="puntoReorden"
                            control={control}
                            rules={{
                                required: 'El punto de reorden es obligatorio',
                                min: { value: 0, message: 'Debe ser mayor o igual a 0' }
                            }}
                            render={({ field }) => (
                                <InputNumber
                                    id="puntoReorden"
                                    {...field}
                                    value={field.value}
                                    onValueChange={(e) => field.onChange(e.value)}
                                    mode="decimal"
                                    minFractionDigits={2}
                                    maxFractionDigits={6}
                                    min={0}
                                    className={errors.puntoReorden ? 'p-invalid' : ''}
                                />
                            )}
                        />
                        {errors.puntoReorden && (
                            <small className="p-error">
                                {errors.puntoReorden.message}
                            </small>
                        )}
                    </div>
                </form>
            </Dialog>
        </div>
    );
};

export default StockList;
