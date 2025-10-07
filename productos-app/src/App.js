import React from 'react';
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { ToastContainer } from 'react-toastify';
import 'react-toastify/dist/ReactToastify.css';
import 'primereact/resources/themes/lara-light-blue/theme.css';
import 'primereact/resources/primereact.min.css';
import 'primeicons/primeicons.css';
import 'primeflex/primeflex.css';

import Navbar from './componentes/Navbar';
import Footer from './componentes/Footer';
import Login from './paginas/Login';
import Registro from './paginas/Registro';
import AdminDashboard from './paginas/AdminDashboard';
import OperadorDashboard from './paginas/OperadorDashboard';
import RutaPrivada from './componentes/RutaPrivada';
import ProductosList from './componentes/productos/ProductosList';
import BodegasList from './componentes/bodegas/BodegasList';
import StockList from './componentes/stock/StockList';
import MovimientosForm from './componentes/movimientos/MovimientosForm';
import KardexList from './componentes/kardex/KardexList';
import AsientosList from './componentes/asientos/AsientosList';
import './App.css';

function App() {
  return (
    <Router>
      <div className="App">
        <Navbar />
        <ToastContainer
          position="top-right"
          autoClose={5000}
          hideProgressBar={false}
          newestOnTop={false}
          closeOnClick
          rtl={false}
          pauseOnFocusLoss
          draggable
          pauseOnHover
          theme="light"
        />
        
        <div className="app-content">
          <Routes>
            <Route path="/login" element={<Login />} />
            <Route path="/registro" element={<Registro />} />
            
            {/* Rutas protegidas */}
            <Route
              path="/admin"
              element={
                <RutaPrivada rolesPermitidos={['ADMIN']}>
                  <AdminDashboard />
                </RutaPrivada>
              }
            />
            
            <Route
              path="/operador"
              element={
                <RutaPrivada rolesPermitidos={['OPERADOR']}>
                  <OperadorDashboard />
                </RutaPrivada>
              }
            />
            
            {/* Módulo de Productos */}
            <Route
              path="/productos"
              element={
                <RutaPrivada rolesPermitidos={['ADMIN', 'OPERADOR']}>
                  <ProductosList />
                </RutaPrivada>
              }
            />
            
            {/* Módulo de Bodegas */}
            <Route
              path="/bodegas"
              element={
                <RutaPrivada rolesPermitidos={['ADMIN', 'OPERADOR']}>
                  <BodegasList />
                </RutaPrivada>
              }
            />
            
            {/* Módulo de Stock */}
            <Route
              path="/stock"
              element={
                <RutaPrivada rolesPermitidos={['ADMIN', 'OPERADOR']}>
                  <StockList />
                </RutaPrivada>
              }
            />
            
            {/* Módulo de Movimientos */}
            <Route
              path="/movimientos"
              element={
                <RutaPrivada rolesPermitidos={['ADMIN', 'OPERADOR']}>
                  <MovimientosForm />
                </RutaPrivada>
              }
            />
            
            {/* Módulo de Kardex */}
            <Route
              path="/kardex"
              element={
                <RutaPrivada rolesPermitidos={['ADMIN', 'OPERADOR']}>
                  <KardexList />
                </RutaPrivada>
              }
            />
            
            {/* Módulo de Asientos Contables */}
            <Route
              path="/asientos"
              element={
                <RutaPrivada rolesPermitidos={['ADMIN', 'OPERADOR']}>
                  <AsientosList />
                </RutaPrivada>
              }
            />
            
            <Route path="/" element={<Navigate to="/login" />} />
          </Routes>
        </div>
        
        <Footer />
      </div>
    </Router>
  );
}

export default App;