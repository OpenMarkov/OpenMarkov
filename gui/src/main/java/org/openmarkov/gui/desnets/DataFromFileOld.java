package org.openmarkov.gui.desnets;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import javax.swing.JOptionPane;
import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;

/**
 * This class deals with values from a data file. The format of the file is and Excel file .xlsx.
 * Each column contains the values for a node and each row is used in one simulation.
 * The first row contains the name of the nodes whose values are given in the file.
 * If there is less rows than the number of simulations, the algorithm iterates circularly
 * and extract the correspondent values in the current simulation. Only the numeric cells are read.
 *
 * @author cmyago
 * @version 1.1 - 24/04/2021
 */
public class DataFromFileOld {
    /**
     * Hashmaps used instead of arrays because in the future data may not be only numeric
     * This list has one hashmap for each row of the file
     */
    List<HashMap> dataList = new ArrayList<HashMap>();

    /**
     * Element of dataList used in the current simulation
     */
    int dataListIndex = -1;


    /**
     * Excel file with the simulation data
     */
    XSSFWorkbook dataWorkbook = null;

    /**
     * DataSheet with the simulation Data
     */
    XSSFSheet dataSheet = null;


    /**
     * Reads into {@code dataList} the numeric values of each row of the first sheet of {@code dataFile}. If the file
     * cannot be read, a message is shown.
     *
     * @param dataFile File where simulation data is stored
     */
    DataFromFileOld(File dataFile) {
        boolean empty = false;
        try {
            FileInputStream fileInputStreaminputStream = new FileInputStream(dataFile);
            dataWorkbook = new XSSFWorkbook(dataFile);
            dataSheet = dataWorkbook.getSheetAt(0);

            Iterator<Row> rowIterator = dataSheet.iterator();
            Row firstRow = rowIterator.next();
            // Traversing over each row of XLSX file
            while (rowIterator.hasNext()) {
                Row row = rowIterator.next();
                HashMap<String, Double> rowHashMap = new HashMap<>();
                Iterator<Cell> cellIterator = row.cellIterator();
                Iterator<Cell> keyCellIterator = firstRow.cellIterator();
                while (cellIterator.hasNext()) {
                    Cell dataCell = cellIterator.next();
                    Cell keyCell = keyCellIterator.next();
                    CellType cellType = dataCell.getCellType();
                    switch (cellType) {
                        case STRING:
//                            System.out.print(dataCell.getStringCellValue() + "\t");
                            break;
                        case NUMERIC:
                            rowHashMap.put(keyCell.getStringCellValue(), dataCell.getNumericCellValue());

//                            System.out.print(dataCell.getNumericCellValue() + "\t");
                            break;
                        case BOOLEAN:
//                            System.out.print(dataCell.getBooleanCellValue() + "\t");
                            break;
                        default:
//                            System.out.print("Default \t");
                    }

                }
                if (!rowHashMap.isEmpty()) {
                    dataList.add(rowHashMap);
                }
            }
            dataWorkbook.close();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "desResultsExcelWriter exception");
            e.printStackTrace();
        }
    }

    /**
     * Moves to the next row, back to the first one after the last, and returns its values by node name.
     *
     * @return the input values used in the current simulation
     */
    public HashMap<String, Double> getInputValues() {

        if ((dataList.size() - 1) == dataListIndex) {
            dataListIndex = 0;
        } else {
            dataListIndex++;
        }
        HashMap<String, Double> thisSimulationData = dataList.get(dataListIndex);
//        System.out.print(Arrays.toString(thisSimulationData.values().toArray()));
        return (thisSimulationData);
    }


}
