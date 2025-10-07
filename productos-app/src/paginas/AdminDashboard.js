import React from 'react';
import { Link } from 'react-router-dom';
import './Dashboard.css';

const AdminDashboard = () => {
  return (
    <div className="dashboard-container">
      <div className="dashboard-header">
        <h1>Panel de Administrador</h1>
        <p>Gestión completa del sistema ERP</p>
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

        <Link to="/asientos" className="dashboard-card">
          <i className="pi pi-book" style={{ fontSize: '3rem' }}></i>
          <h3>Asientos Contables</h3>
          <p>Ver asientos generados</p>
        </Link>

        <div className="dashboard-card" style={{ opacity: 0.6, cursor: 'not-allowed' }}>
          <i className="pi pi-users" style={{ fontSize: '3rem' }}></i>
          <h3>Usuarios</h3>
          <p>Gestionar usuarios (Próximamente)</p>
        </div>

        <div className="dashboard-card" style={{ opacity: 0.6, cursor: 'not-allowed' }}>
          <i className="pi pi-chart-line" style={{ fontSize: '3rem' }}></i>
          <h3>Reportes</h3>
          <p>Informes y estadísticas (Próximamente)</p>
        </div>
      </div>
    </div>
  );
};

export default AdminDashboard;
