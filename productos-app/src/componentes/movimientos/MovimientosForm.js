import React, { useState, useEffect, useRef } from 'react';
import { TabView, TabPanel } from 'primereact/tabview';
import { Card } from 'primereact/card';
import { Button } from 'primereact/button';
import { InputNumber } from 'primereact/inputnumber';
import { InputText } from 'primereact/inputtext';
import { Dropdown } from 'primereact/dropdown';
import { Toast } from 'primereact/toast';
import { useForm, Controller } from 'react-hook-form';
import { v4 as uuidv4 } from 'uuid';
import movimientosService from '../../services/movimientosService';
import productosService from '../../services/productosService';
import bodegasService from '../../services/bodegasService';
import './MovimientosForm.css';

/**
 * Módulo de Movimientos de Inventario con Tabs
 * 
 * Tabs:
 * 1. Existencia Inicial
 * 2. Entradas (compra/ajuste/devolución)
 * 3. Salidas (venta/consumo/ajuste) - costo promedio automático
 * 4. Transferencias (bodega origen → destino)
 * 
 * Features:
 * - UUID automático para idempotencyKey
 * - Validaciones con React Hook Form
 * - Toast notifications
 * - Limpiar form después de confirmar
 * - Refresh kardex (futuro)
 */
const MovimientosForm = () => {
    const [productos, setProductos] = useState([]);
    const [bodegas, setBodegas] = useState([]);
    const [activeIndex, setActiveIndex] = useState(0);
    
    const toast = useRef(null);
    
    // Form para Existencia Inicial
    const {
        control: controlInicial,
        handleSubmit: handleSubmitInicial,
        reset: resetInicial,
        formState: { errors: errorsInicial }
    } = useForm({
        defaultValues: {
            productoId: null,
            bodegaId: null,
            cantidad: 0,
            costoUnitario: 0,
            referencia: '',
            idempotencyKey: uuidv4()
        }
    });
    
    // Form para Entradas
    const {
        control: controlEntrada,
        handleSubmit: handleSubmitEntrada,
        reset: resetEntrada,
        formState: { errors: errorsEntrada }
    } = useForm({
        defaultValues: {
            productoId: null,
            bodegaId: null,
            cantidad: 0,
            costoUnitario: 0,
            tipo: 'COMPRA',
            referencia: '',
            idempotencyKey: uuidv4()
        }
    });
    
    // Form para Salidas
    const {
        control: controlSalida,
        handleSubmit: handleSubmitSalida,
        reset: resetSalida,
        formState: { errors: errorsSalida }
    } = useForm({
        defaultValues: {
            productoId: null,
            bodegaId: null,
            cantidad: 0,
            tipo: 'VENTA',
            referencia: '',
            idempotencyKey: uuidv4()
        }
    });
    
    // Form para Transferencias
    const {
        control: controlTransferencia,
        handleSubmit: handleSubmitTransferencia,
        reset: resetTransferencia,
        formState: { errors: errorsTransferencia }
    } = useForm({
        defaultValues: {
            productoId: null,
            bodegaOrigenId: null,
            bodegaDestinoId: null,
            cantidad: 0,
            referencia: '',
            idempotencyKey: uuidv4()
        }
    });
    
    /**
     * Cargar catálogos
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
        loadCatalogos();
    }, []);
    
    /**
     * Registrar Existencia Inicial
     */
    const onSubmitInicial = async (data) => {
        try {
            await movimientosService.registrarExistenciaInicial(data);
            
            // Limpiar form con nuevo UUID
            resetInicial({
                productoId: null,
                bodegaId: null,
                cantidad: 0,
                costoUnitario: 0,
                referencia: '',
                idempotencyKey: uuidv4()
            });
            
        } catch (error) {
            console.error('Error registrando existencia inicial:', error);
        }
    };
    
    /**
     * Registrar Entrada
     */
    const onSubmitEntrada = async (data) => {
        try {
            await movimientosService.registrarEntrada(data);
            
            resetEntrada({
                productoId: null,
                bodegaId: null,
                cantidad: 0,
                costoUnitario: 0,
                tipo: 'COMPRA',
                referencia: '',
                idempotencyKey: uuidv4()
            });
            
        } catch (error) {
            console.error('Error registrando entrada:', error);
        }
    };
    
    /**
     * Registrar Salida
     */
    const onSubmitSalida = async (data) => {
        try {
            await movimientosService.registrarSalida(data);
            
            resetSalida({
                productoId: null,
                bodegaId: null,
                cantidad: 0,
                tipo: 'VENTA',
                referencia: '',
                idempotencyKey: uuidv4()
            });
            
        } catch (error) {
            console.error('Error registrando salida:', error);
        }
    };
    
    /**
     * Registrar Transferencia
     */
    const onSubmitTransferencia = async (data) => {
        try {
            await movimientosService.registrarTransferencia(data);
            
            resetTransferencia({
                productoId: null,
                bodegaOrigenId: null,
                bodegaDestinoId: null,
                cantidad: 0,
                referencia: '',
                idempotencyKey: uuidv4()
            });
            
        } catch (error) {
            console.error('Error registrando transferencia:', error);
        }
    };
    
    const tiposEntrada = [
        { label: 'Compra', value: 'COMPRA' },
        { label: 'Ajuste Positivo', value: 'AJUSTE' },
        { label: 'Devolución', value: 'DEVOLUCION' }
    ];
    
    const tiposSalida = [
        { label: 'Venta', value: 'VENTA' },
        { label: 'Consumo', value: 'CONSUMO' },
        { label: 'Ajuste Negativo', value: 'AJUSTE' }
    ];
    
    return (
        <div className="movimientos-container">
            <Toast ref={toast} />
            
            <Card title="Movimientos de Inventario" className="movimientos-card">
                <TabView activeIndex={activeIndex} onTabChange={(e) => setActiveIndex(e.index)}>
                    
                    {/* TAB 1: EXISTENCIA INICIAL */}
                    <TabPanel header="Existencia Inicial" leftIcon="pi pi-database">
                        <div className="p-fluid">
                            <form onSubmit={handleSubmitInicial(onSubmitInicial)}>
                                <div className="field">
                                    <label htmlFor="productoInicial" className="font-bold">
                                        Producto <span className="text-red-500">*</span>
                                    </label>
                                    <Controller
                                        name="productoId"
                                        control={controlInicial}
                                        rules={{ required: 'El producto es obligatorio' }}
                                        render={({ field }) => (
                                            <Dropdown
                                                id="productoInicial"
                                                {...field}
                                                options={productos}
                                                optionLabel={(option) => `${option.codigo} - ${option.nombre}`}
                                                optionValue="id"
                                                placeholder="Seleccione un producto"
                                                filter
                                                className={errorsInicial.productoId ? 'p-invalid' : ''}
                                            />
                                        )}
                                    />
                                    {errorsInicial.productoId && (
                                        <small className="p-error">{errorsInicial.productoId.message}</small>
                                    )}
                                </div>
                                
                                <div className="field">
                                    <label htmlFor="bodegaInicial" className="font-bold">
                                        Bodega <span className="text-red-500">*</span>
                                    </label>
                                    <Controller
                                        name="bodegaId"
                                        control={controlInicial}
                                        rules={{ required: 'La bodega es obligatoria' }}
                                        render={({ field }) => (
                                            <Dropdown
                                                id="bodegaInicial"
                                                {...field}
                                                options={bodegas}
                                                optionLabel={(option) => `${option.codigo} - ${option.nombre}`}
                                                optionValue="id"
                                                placeholder="Seleccione una bodega"
                                                filter
                                                className={errorsInicial.bodegaId ? 'p-invalid' : ''}
                                            />
                                        )}
                                    />
                                    {errorsInicial.bodegaId && (
                                        <small className="p-error">{errorsInicial.bodegaId.message}</small>
                                    )}
                                </div>
                                
                                <div className="field">
                                    <label htmlFor="cantidadInicial" className="font-bold">
                                        Cantidad <span className="text-red-500">*</span>
                                    </label>
                                    <Controller
                                        name="cantidad"
                                        control={controlInicial}
                                        rules={{
                                            required: 'La cantidad es obligatoria',
                                            min: { value: 0.01, message: 'Debe ser mayor a 0' }
                                        }}
                                        render={({ field }) => (
                                            <InputNumber
                                                id="cantidadInicial"
                                                {...field}
                                                value={field.value}
                                                onValueChange={(e) => field.onChange(e.value)}
                                                mode="decimal"
                                                minFractionDigits={2}
                                                maxFractionDigits={6}
                                                min={0}
                                                className={errorsInicial.cantidad ? 'p-invalid' : ''}
                                            />
                                        )}
                                    />
                                    {errorsInicial.cantidad && (
                                        <small className="p-error">{errorsInicial.cantidad.message}</small>
                                    )}
                                </div>
                                
                                <div className="field">
                                    <label htmlFor="costoInicial" className="font-bold">
                                        Costo Unitario <span className="text-red-500">*</span>
                                    </label>
                                    <Controller
                                        name="costoUnitario"
                                        control={controlInicial}
                                        rules={{
                                            required: 'El costo unitario es obligatorio',
                                            min: { value: 0, message: 'Debe ser mayor o igual a 0' }
                                        }}
                                        render={({ field }) => (
                                            <InputNumber
                                                id="costoInicial"
                                                {...field}
                                                value={field.value}
                                                onValueChange={(e) => field.onChange(e.value)}
                                                mode="currency"
                                                currency="USD"
                                                locale="en-US"
                                                minFractionDigits={2}
                                                maxFractionDigits={6}
                                                min={0}
                                                className={errorsInicial.costoUnitario ? 'p-invalid' : ''}
                                            />
                                        )}
                                    />
                                    {errorsInicial.costoUnitario && (
                                        <small className="p-error">{errorsInicial.costoUnitario.message}</small>
                                    )}
                                </div>
                                
                                <div className="field">
                                    <label htmlFor="referenciaInicial" className="font-bold">
                                        Referencia
                                    </label>
                                    <Controller
                                        name="referencia"
                                        control={controlInicial}
                                        render={({ field }) => (
                                            <InputText
                                                id="referenciaInicial"
                                                {...field}
                                                placeholder="Ej: INV-INICIAL-2024"
                                            />
                                        )}
                                    />
                                </div>
                                
                                <div className="field">
                                    <label className="font-bold">Clave de Idempotencia (UUID)</label>
                                    <Controller
                                        name="idempotencyKey"
                                        control={controlInicial}
                                        render={({ field }) => (
                                            <InputText {...field} disabled />
                                        )}
                                    />
                                    <small className="text-muted">Se genera automáticamente</small>
                                </div>
                                
                                <Button
                                    type="submit"
                                    label="Registrar Existencia Inicial"
                                    icon="pi pi-check"
                                    className="p-button-success mt-3"
                                />
                            </form>
                        </div>
                    </TabPanel>
                    
                    {/* TAB 2: ENTRADAS */}
                    <TabPanel header="Entradas" leftIcon="pi pi-arrow-down">
                        <div className="p-fluid">
                            <form onSubmit={handleSubmitEntrada(onSubmitEntrada)}>
                                <div className="field">
                                    <label htmlFor="tipoEntrada" className="font-bold">
                                        Tipo de Entrada <span className="text-red-500">*</span>
                                    </label>
                                    <Controller
                                        name="tipo"
                                        control={controlEntrada}
                                        rules={{ required: 'El tipo es obligatorio' }}
                                        render={({ field }) => (
                                            <Dropdown
                                                id="tipoEntrada"
                                                {...field}
                                                options={tiposEntrada}
                                                placeholder="Seleccione tipo"
                                                className={errorsEntrada.tipo ? 'p-invalid' : ''}
                                            />
                                        )}
                                    />
                                    {errorsEntrada.tipo && (
                                        <small className="p-error">{errorsEntrada.tipo.message}</small>
                                    )}
                                </div>
                                
                                <div className="field">
                                    <label htmlFor="productoEntrada" className="font-bold">
                                        Producto <span className="text-red-500">*</span>
                                    </label>
                                    <Controller
                                        name="productoId"
                                        control={controlEntrada}
                                        rules={{ required: 'El producto es obligatorio' }}
                                        render={({ field }) => (
                                            <Dropdown
                                                id="productoEntrada"
                                                {...field}
                                                options={productos}
                                                optionLabel={(option) => `${option.codigo} - ${option.nombre}`}
                                                optionValue="id"
                                                placeholder="Seleccione un producto"
                                                filter
                                                className={errorsEntrada.productoId ? 'p-invalid' : ''}
                                            />
                                        )}
                                    />
                                    {errorsEntrada.productoId && (
                                        <small className="p-error">{errorsEntrada.productoId.message}</small>
                                    )}
                                </div>
                                
                                <div className="field">
                                    <label htmlFor="bodegaEntrada" className="font-bold">
                                        Bodega <span className="text-red-500">*</span>
                                    </label>
                                    <Controller
                                        name="bodegaId"
                                        control={controlEntrada}
                                        rules={{ required: 'La bodega es obligatoria' }}
                                        render={({ field }) => (
                                            <Dropdown
                                                id="bodegaEntrada"
                                                {...field}
                                                options={bodegas}
                                                optionLabel={(option) => `${option.codigo} - ${option.nombre}`}
                                                optionValue="id"
                                                placeholder="Seleccione una bodega"
                                                filter
                                                className={errorsEntrada.bodegaId ? 'p-invalid' : ''}
                                            />
                                        )}
                                    />
                                    {errorsEntrada.bodegaId && (
                                        <small className="p-error">{errorsEntrada.bodegaId.message}</small>
                                    )}
                                </div>
                                
                                <div className="field">
                                    <label htmlFor="cantidadEntrada" className="font-bold">
                                        Cantidad <span className="text-red-500">*</span>
                                    </label>
                                    <Controller
                                        name="cantidad"
                                        control={controlEntrada}
                                        rules={{
                                            required: 'La cantidad es obligatoria',
                                            min: { value: 0.01, message: 'Debe ser mayor a 0' }
                                        }}
                                        render={({ field }) => (
                                            <InputNumber
                                                id="cantidadEntrada"
                                                {...field}
                                                value={field.value}
                                                onValueChange={(e) => field.onChange(e.value)}
                                                mode="decimal"
                                                minFractionDigits={2}
                                                maxFractionDigits={6}
                                                min={0}
                                                className={errorsEntrada.cantidad ? 'p-invalid' : ''}
                                            />
                                        )}
                                    />
                                    {errorsEntrada.cantidad && (
                                        <small className="p-error">{errorsEntrada.cantidad.message}</small>
                                    )}
                                </div>
                                
                                <div className="field">
                                    <label htmlFor="costoEntrada" className="font-bold">
                                        Costo Unitario <span className="text-red-500">*</span>
                                    </label>
                                    <Controller
                                        name="costoUnitario"
                                        control={controlEntrada}
                                        rules={{
                                            required: 'El costo unitario es obligatorio',
                                            min: { value: 0, message: 'Debe ser mayor o igual a 0' }
                                        }}
                                        render={({ field }) => (
                                            <InputNumber
                                                id="costoEntrada"
                                                {...field}
                                                value={field.value}
                                                onValueChange={(e) => field.onChange(e.value)}
                                                mode="currency"
                                                currency="USD"
                                                locale="en-US"
                                                minFractionDigits={2}
                                                maxFractionDigits={6}
                                                min={0}
                                                className={errorsEntrada.costoUnitario ? 'p-invalid' : ''}
                                            />
                                        )}
                                    />
                                    {errorsEntrada.costoUnitario && (
                                        <small className="p-error">{errorsEntrada.costoUnitario.message}</small>
                                    )}
                                </div>
                                
                                <div className="field">
                                    <label htmlFor="referenciaEntrada" className="font-bold">
                                        Referencia
                                    </label>
                                    <Controller
                                        name="referencia"
                                        control={controlEntrada}
                                        render={({ field }) => (
                                            <InputText
                                                id="referenciaEntrada"
                                                {...field}
                                                placeholder="Ej: FACTURA-001"
                                            />
                                        )}
                                    />
                                </div>
                                
                                <div className="field">
                                    <label className="font-bold">Clave de Idempotencia (UUID)</label>
                                    <Controller
                                        name="idempotencyKey"
                                        control={controlEntrada}
                                        render={({ field }) => (
                                            <InputText {...field} disabled />
                                        )}
                                    />
                                    <small className="text-muted">Se genera automáticamente</small>
                                </div>
                                
                                <Button
                                    type="submit"
                                    label="Registrar Entrada"
                                    icon="pi pi-check"
                                    className="p-button-success mt-3"
                                />
                            </form>
                        </div>
                    </TabPanel>
                    
                    {/* TAB 3: SALIDAS */}
                    <TabPanel header="Salidas" leftIcon="pi pi-arrow-up">
                        <div className="p-fluid">
                            <form onSubmit={handleSubmitSalida(onSubmitSalida)}>
                                <div className="alert alert-info mb-3">
                                    <i className="pi pi-info-circle mr-2"></i>
                                    <strong>Nota:</strong> El costo unitario se calculará automáticamente usando el promedio ponderado vigente.
                                </div>
                                
                                <div className="field">
                                    <label htmlFor="tipoSalida" className="font-bold">
                                        Tipo de Salida <span className="text-red-500">*</span>
                                    </label>
                                    <Controller
                                        name="tipo"
                                        control={controlSalida}
                                        rules={{ required: 'El tipo es obligatorio' }}
                                        render={({ field }) => (
                                            <Dropdown
                                                id="tipoSalida"
                                                {...field}
                                                options={tiposSalida}
                                                placeholder="Seleccione tipo"
                                                className={errorsSalida.tipo ? 'p-invalid' : ''}
                                            />
                                        )}
                                    />
                                    {errorsSalida.tipo && (
                                        <small className="p-error">{errorsSalida.tipo.message}</small>
                                    )}
                                </div>
                                
                                <div className="field">
                                    <label htmlFor="productoSalida" className="font-bold">
                                        Producto <span className="text-red-500">*</span>
                                    </label>
                                    <Controller
                                        name="productoId"
                                        control={controlSalida}
                                        rules={{ required: 'El producto es obligatorio' }}
                                        render={({ field }) => (
                                            <Dropdown
                                                id="productoSalida"
                                                {...field}
                                                options={productos}
                                                optionLabel={(option) => `${option.codigo} - ${option.nombre}`}
                                                optionValue="id"
                                                placeholder="Seleccione un producto"
                                                filter
                                                className={errorsSalida.productoId ? 'p-invalid' : ''}
                                            />
                                        )}
                                    />
                                    {errorsSalida.productoId && (
                                        <small className="p-error">{errorsSalida.productoId.message}</small>
                                    )}
                                </div>
                                
                                <div className="field">
                                    <label htmlFor="bodegaSalida" className="font-bold">
                                        Bodega <span className="text-red-500">*</span>
                                    </label>
                                    <Controller
                                        name="bodegaId"
                                        control={controlSalida}
                                        rules={{ required: 'La bodega es obligatoria' }}
                                        render={({ field }) => (
                                            <Dropdown
                                                id="bodegaSalida"
                                                {...field}
                                                options={bodegas}
                                                optionLabel={(option) => `${option.codigo} - ${option.nombre}`}
                                                optionValue="id"
                                                placeholder="Seleccione una bodega"
                                                filter
                                                className={errorsSalida.bodegaId ? 'p-invalid' : ''}
                                            />
                                        )}
                                    />
                                    {errorsSalida.bodegaId && (
                                        <small className="p-error">{errorsSalida.bodegaId.message}</small>
                                    )}
                                </div>
                                
                                <div className="field">
                                    <label htmlFor="cantidadSalida" className="font-bold">
                                        Cantidad <span className="text-red-500">*</span>
                                    </label>
                                    <Controller
                                        name="cantidad"
                                        control={controlSalida}
                                        rules={{
                                            required: 'La cantidad es obligatoria',
                                            min: { value: 0.01, message: 'Debe ser mayor a 0' }
                                        }}
                                        render={({ field }) => (
                                            <InputNumber
                                                id="cantidadSalida"
                                                {...field}
                                                value={field.value}
                                                onValueChange={(e) => field.onChange(e.value)}
                                                mode="decimal"
                                                minFractionDigits={2}
                                                maxFractionDigits={6}
                                                min={0}
                                                className={errorsSalida.cantidad ? 'p-invalid' : ''}
                                            />
                                        )}
                                    />
                                    {errorsSalida.cantidad && (
                                        <small className="p-error">{errorsSalida.cantidad.message}</small>
                                    )}
                                </div>
                                
                                <div className="field">
                                    <label htmlFor="referenciaSalida" className="font-bold">
                                        Referencia
                                    </label>
                                    <Controller
                                        name="referencia"
                                        control={controlSalida}
                                        render={({ field }) => (
                                            <InputText
                                                id="referenciaSalida"
                                                {...field}
                                                placeholder="Ej: VENTA-001"
                                            />
                                        )}
                                    />
                                </div>
                                
                                <div className="field">
                                    <label className="font-bold">Clave de Idempotencia (UUID)</label>
                                    <Controller
                                        name="idempotencyKey"
                                        control={controlSalida}
                                        render={({ field }) => (
                                            <InputText {...field} disabled />
                                        )}
                                    />
                                    <small className="text-muted">Se genera automáticamente</small>
                                </div>
                                
                                <Button
                                    type="submit"
                                    label="Registrar Salida"
                                    icon="pi pi-check"
                                    className="p-button-warning mt-3"
                                />
                            </form>
                        </div>
                    </TabPanel>
                    
                    {/* TAB 4: TRANSFERENCIAS */}
                    <TabPanel header="Transferencias" leftIcon="pi pi-arrow-right-arrow-left">
                        <div className="p-fluid">
                            <form onSubmit={handleSubmitTransferencia(onSubmitTransferencia)}>
                                <div className="field">
                                    <label htmlFor="productoTransferencia" className="font-bold">
                                        Producto <span className="text-red-500">*</span>
                                    </label>
                                    <Controller
                                        name="productoId"
                                        control={controlTransferencia}
                                        rules={{ required: 'El producto es obligatorio' }}
                                        render={({ field }) => (
                                            <Dropdown
                                                id="productoTransferencia"
                                                {...field}
                                                options={productos}
                                                optionLabel={(option) => `${option.codigo} - ${option.nombre}`}
                                                optionValue="id"
                                                placeholder="Seleccione un producto"
                                                filter
                                                className={errorsTransferencia.productoId ? 'p-invalid' : ''}
                                            />
                                        )}
                                    />
                                    {errorsTransferencia.productoId && (
                                        <small className="p-error">{errorsTransferencia.productoId.message}</small>
                                    )}
                                </div>
                                
                                <div className="field">
                                    <label htmlFor="bodegaOrigen" className="font-bold">
                                        Bodega Origen <span className="text-red-500">*</span>
                                    </label>
                                    <Controller
                                        name="bodegaOrigenId"
                                        control={controlTransferencia}
                                        rules={{ required: 'La bodega origen es obligatoria' }}
                                        render={({ field }) => (
                                            <Dropdown
                                                id="bodegaOrigen"
                                                {...field}
                                                options={bodegas}
                                                optionLabel={(option) => `${option.codigo} - ${option.nombre}`}
                                                optionValue="id"
                                                placeholder="Seleccione bodega origen"
                                                filter
                                                className={errorsTransferencia.bodegaOrigenId ? 'p-invalid' : ''}
                                            />
                                        )}
                                    />
                                    {errorsTransferencia.bodegaOrigenId && (
                                        <small className="p-error">{errorsTransferencia.bodegaOrigenId.message}</small>
                                    )}
                                </div>
                                
                                <div className="field">
                                    <label htmlFor="bodegaDestino" className="font-bold">
                                        Bodega Destino <span className="text-red-500">*</span>
                                    </label>
                                    <Controller
                                        name="bodegaDestinoId"
                                        control={controlTransferencia}
                                        rules={{ required: 'La bodega destino es obligatoria' }}
                                        render={({ field }) => (
                                            <Dropdown
                                                id="bodegaDestino"
                                                {...field}
                                                options={bodegas}
                                                optionLabel={(option) => `${option.codigo} - ${option.nombre}`}
                                                optionValue="id"
                                                placeholder="Seleccione bodega destino"
                                                filter
                                                className={errorsTransferencia.bodegaDestinoId ? 'p-invalid' : ''}
                                            />
                                        )}
                                    />
                                    {errorsTransferencia.bodegaDestinoId && (
                                        <small className="p-error">{errorsTransferencia.bodegaDestinoId.message}</small>
                                    )}
                                </div>
                                
                                <div className="field">
                                    <label htmlFor="cantidadTransferencia" className="font-bold">
                                        Cantidad <span className="text-red-500">*</span>
                                    </label>
                                    <Controller
                                        name="cantidad"
                                        control={controlTransferencia}
                                        rules={{
                                            required: 'La cantidad es obligatoria',
                                            min: { value: 0.01, message: 'Debe ser mayor a 0' }
                                        }}
                                        render={({ field }) => (
                                            <InputNumber
                                                id="cantidadTransferencia"
                                                {...field}
                                                value={field.value}
                                                onValueChange={(e) => field.onChange(e.value)}
                                                mode="decimal"
                                                minFractionDigits={2}
                                                maxFractionDigits={6}
                                                min={0}
                                                className={errorsTransferencia.cantidad ? 'p-invalid' : ''}
                                            />
                                        )}
                                    />
                                    {errorsTransferencia.cantidad && (
                                        <small className="p-error">{errorsTransferencia.cantidad.message}</small>
                                    )}
                                </div>
                                
                                <div className="field">
                                    <label htmlFor="referenciaTransferencia" className="font-bold">
                                        Referencia
                                    </label>
                                    <Controller
                                        name="referencia"
                                        control={controlTransferencia}
                                        render={({ field }) => (
                                            <InputText
                                                id="referenciaTransferencia"
                                                {...field}
                                                placeholder="Ej: TRANS-001"
                                            />
                                        )}
                                    />
                                </div>
                                
                                <div className="field">
                                    <label className="font-bold">Clave de Idempotencia (UUID)</label>
                                    <Controller
                                        name="idempotencyKey"
                                        control={controlTransferencia}
                                        render={({ field }) => (
                                            <InputText {...field} disabled />
                                        )}
                                    />
                                    <small className="text-muted">Se genera automáticamente</small>
                                </div>
                                
                                <Button
                                    type="submit"
                                    label="Registrar Transferencia"
                                    icon="pi pi-check"
                                    className="p-button-info mt-3"
                                />
                            </form>
                        </div>
                    </TabPanel>
                    
                </TabView>
            </Card>
        </div>
    );
};

export default MovimientosForm;
