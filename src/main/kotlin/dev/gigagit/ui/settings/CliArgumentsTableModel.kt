package dev.gigagit.ui.settings

import dev.gigagit.domain.model.CliArgument
import javax.swing.table.AbstractTableModel

internal class CliArgumentsTableModel : AbstractTableModel() {
    private val rows = mutableListOf<CliArgument>()

    override fun getRowCount(): Int = rows.size

    override fun getColumnCount(): Int = 3

    override fun getColumnName(column: Int): String = when (column) {
        0 -> "Включён"
        1 -> "Ключ"
        else -> "Значение"
    }

    override fun getColumnClass(columnIndex: Int): Class<*> =
        if (columnIndex == 0) Boolean::class.javaObjectType else String::class.java

    override fun isCellEditable(rowIndex: Int, columnIndex: Int): Boolean = true

    override fun getValueAt(rowIndex: Int, columnIndex: Int): Any = when (columnIndex) {
        0 -> rows[rowIndex].enabled
        1 -> rows[rowIndex].key
        else -> rows[rowIndex].value
    }

    override fun setValueAt(value: Any?, rowIndex: Int, columnIndex: Int) {
        val row = rows[rowIndex]
        rows[rowIndex] = when (columnIndex) {
            0 -> row.copy(enabled = value as? Boolean ?: false)
            1 -> row.copy(key = value?.toString().orEmpty())
            else -> row.copy(value = value?.toString().orEmpty())
        }
        fireTableCellUpdated(rowIndex, columnIndex)
    }

    fun setRows(values: List<CliArgument>) {
        rows.clear()
        rows.addAll(values)
        fireTableDataChanged()
    }

    fun rows(): List<CliArgument> = rows.toList()

    fun addRow() {
        rows.add(CliArgument())
        fireTableRowsInserted(rows.lastIndex, rows.lastIndex)
    }

    fun removeRow(index: Int) {
        if (index !in rows.indices) return
        rows.removeAt(index)
        fireTableRowsDeleted(index, index)
    }

    fun move(index: Int, offset: Int): Int {
        val target = index + offset
        if (index !in rows.indices || target !in rows.indices) return index
        val value = rows.removeAt(index)
        rows.add(target, value)
        fireTableDataChanged()
        return target
    }
}
