package com.epn.expensetracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.epn.expensetracker.data.local.ExpenseEntity
import com.epn.expensetracker.data.repository.ExpenseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ExpenseViewModel(
    private val repository: ExpenseRepository,
    recordatorioActivoInicial: Boolean = true,
    horaRecordatorioInicial: Int = 21,
    minutoRecordatorioInicial: Int = 0
) : ViewModel() {

    // ---------- FORMULARIO ----------
    private val _monto = MutableStateFlow("")
    val monto: StateFlow<String> = _monto.asStateFlow()

    private val _descripcion = MutableStateFlow("")
    val descripcion: StateFlow<String> = _descripcion.asStateFlow()

    private val _categoriaSeleccionada = MutableStateFlow("Comida")
    val categoriaSeleccionada: StateFlow<String> = _categoriaSeleccionada.asStateFlow()

    // ---------- EDICIÓN ----------
    private val _gastoEnEdicion = MutableStateFlow<ExpenseEntity?>(null)
    val gastoEnEdicion: StateFlow<ExpenseEntity?> = _gastoEnEdicion.asStateFlow()

    // ---------- RECORDATORIO ----------
    private val _recordatorioActivo = MutableStateFlow(recordatorioActivoInicial)
    val recordatorioActivo: StateFlow<Boolean> = _recordatorioActivo.asStateFlow()

    private val _horaRecordatorio = MutableStateFlow(horaRecordatorioInicial)
    val horaRecordatorio: StateFlow<Int> = _horaRecordatorio.asStateFlow()

    private val _minutoRecordatorio = MutableStateFlow(minutoRecordatorioInicial)
    val minutoRecordatorio: StateFlow<Int> = _minutoRecordatorio.asStateFlow()

    // ---------- DATA ----------
    val gastos = repository.todosLosGastos
    val total = repository.totalGeneral
    val categorias = listOf("Comida", "Transporte", "Entretenimiento", "Servicios", "Otros")

    // ---------- FORMULARIO ----------
    fun actualizarMonto(valor: String) {
        if (valor.isEmpty() || valor.matches(Regex("^\\d*\\.?\\d*$"))) {
            _monto.value = valor
        }
    }

    fun actualizarDescripcion(valor: String) {
        _descripcion.value = valor
    }

    fun seleccionarCategoria(categoria: String) {
        _categoriaSeleccionada.value = categoria
    }

    // ---------- CREAR GASTO ----------
    fun guardarGasto() {
        val montoDouble = _monto.value.toDoubleOrNull()
        if (montoDouble == null || montoDouble <= 0) return
        if (_descripcion.value.isBlank()) return

        viewModelScope.launch {
            val nuevoGasto = ExpenseEntity(
                monto = montoDouble,
                descripcion = _descripcion.value.trim(),
                categoria = _categoriaSeleccionada.value
            )
            repository.agregar(nuevoGasto)
            limpiarFormulario()
        }
    }

    // ---------- EDITAR GASTO ----------
    fun iniciarEdicion(gasto: ExpenseEntity) {
        _gastoEnEdicion.value = gasto
        _monto.value = gasto.monto.toString()
        _descripcion.value = gasto.descripcion
        _categoriaSeleccionada.value = gasto.categoria
    }

    fun guardarCambios() {
        val gastoActual = _gastoEnEdicion.value ?: return
        val montoDouble = _monto.value.toDoubleOrNull() ?: return
        if (montoDouble <= 0 || _descripcion.value.isBlank()) return

        viewModelScope.launch {
            val gastoActualizado = gastoActual.copy(
                monto = montoDouble,
                descripcion = _descripcion.value.trim(),
                categoria = _categoriaSeleccionada.value,
                fecha = System.currentTimeMillis()   // <-- actualiza la fecha al editar
            )
            repository.actualizar(gastoActualizado)
            _gastoEnEdicion.value = null
            limpiarFormulario()
        }
    }

    fun cancelarEdicion() {
        _gastoEnEdicion.value = null
        limpiarFormulario()
    }

    // ---------- ELIMINAR ----------
    fun eliminarGasto(gasto: ExpenseEntity) {
        viewModelScope.launch {
            repository.eliminar(gasto)
        }
    }

    // ---------- RECORDATORIO ----------
    fun cambiarEstadoRecordatorio(estado: Boolean) {
        _recordatorioActivo.value = estado
    }

    fun actualizarHoraRecordatorio(hora: Int, minuto: Int) {
        _horaRecordatorio.value = hora
        _minutoRecordatorio.value = minuto
    }

    // ---------- UTIL ----------
    private fun limpiarFormulario() {
        _monto.value = ""
        _descripcion.value = ""
        _categoriaSeleccionada.value = categorias.first()
    }
}

/**
 * Factory
 */
class ExpenseViewModelFactory(
    private val repository: ExpenseRepository,
    private val recordatorioActivo: Boolean,
    private val horaRecordatorio: Int,
    private val minutoRecordatorio: Int
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ExpenseViewModel::class.java)) {
            return ExpenseViewModel(
                repository,
                recordatorioActivo,
                horaRecordatorio,
                minutoRecordatorio
            ) as T
        }
        throw IllegalArgumentException("ViewModel desconocido")
    }
}
