package com.citi.cosmos.gbasic.ui.runtime;

/**
 * Grid cell coordinates reported by window.at(partName) inside a `cells` container.
 */
public record GbCellPosition(int row, int column, int across) {
}
