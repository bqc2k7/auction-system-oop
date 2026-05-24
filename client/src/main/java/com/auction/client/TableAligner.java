package com.auction.client;

import javafx.geometry.Pos;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;

public final class TableAligner {
    private TableAligner() {
    }

    public static <S, T> void alignColumn(TableColumn<S, T> column, Pos alignment) {
        var originalCellFactory = column.getCellFactory();
        column.setCellFactory(col -> {
            TableCell<S, T> cell;
            if (originalCellFactory != null) {
                cell = originalCellFactory.call(col);
            } else {
                cell = new TableCell<>() {
                    @Override
                    protected void updateItem(T item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || item == null) {
                            setText(null);
                            setGraphic(null);
                        } else {
                            setText(item.toString());
                        }
                    }
                };
            }
            String alignStyle = switch (alignment) {
                case CENTER -> "-fx-alignment: CENTER;";
                case CENTER_RIGHT -> "-fx-alignment: CENTER-RIGHT;";
                default -> "-fx-alignment: CENTER-LEFT;";
            };
            cell.setStyle(alignStyle);
            return cell;
        });
    }

    public static <S, T> void center(TableColumn<S, T> column) {
        alignColumn(column, Pos.CENTER);
    }

    public static <S, T> void alignLeft(TableColumn<S, T> column) {
        alignColumn(column, Pos.CENTER_LEFT);
    }

    public static <S, T> void alignRight(TableColumn<S, T> column) {
        alignColumn(column, Pos.CENTER_RIGHT);
    }
}
