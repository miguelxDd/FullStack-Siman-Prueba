import React from 'react';
import { Link } from 'react-router-dom';
import './Dashboard.css';

const OperadorDashboard = () => {
  return (
    <div className="dashboard-container">
      <div className="dashboard-header">
        <h1>Panel de Operador</h1>
        <p>Bienvenido al sistema de gestión de inventario</p>
      </div>

      <div className="dashboard-grid">
        <Link to="/productos" className="dashboard-card">
          <i className="pi pi-box" style={{ fontSize: '3rem' }}></i>
          <h3>Productos</h3>
          <p>Gestionar catálogo de productos</p>
        </Link>

        <Link to="/bodegas" className="dashboard-card">
          <i className="pi pi-warehouse" style={{ fontSize: '3rem' }}></i>
          <h3>Bodegas</h3>
          <p>Administrar almacenes</p>
        </Link>

        <Link to="/stock" className="dashboard-card">
          <i className="pi pi-chart-bar" style={{ fontSize: '3rem' }}></i>
          <h3>Stock</h3>
          <p>Ver existencias por bodega</p>
        </Link>

        <Link to="/movimientos" className="dashboard-card">
          <i className="pi pi-arrows-h" style={{ fontSize: '3rem' }}></i>
          <h3>Movimientos</h3>
          <p>Registrar entradas, salidas y ajustes</p>
        </Link>

        <Link to="/kardex" className="dashboard-card">
          <i className="pi pi-list" style={{ fontSize: '3rem' }}></i>
          <h3>Kardex</h3>
          <p>Historial de movimientos</p>
        </Link>
      </div>
    </div>
  );
};

export default OperadorDashboard;
