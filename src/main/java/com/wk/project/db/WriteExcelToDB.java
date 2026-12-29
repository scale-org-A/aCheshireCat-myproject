package com.wk.project.db;

import cn.net.drm.io.IOUtils;
import com.wk.project.utils.DrmFileDecryptUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.SneakyThrows;
import org.apache.poi.ss.usermodel.*;
import org.junit.Test;

import java.io.FileInputStream;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class WriteExcelToDB {

    static String URL = "jdbc:mysql://10.201.125.87:3306";

    static String DRIVER = "com.mysql.cj.jdbc.Driver";
    static String USERNAME = "root";
    static String PASSWORD = "Longi@ldp_idaasecs2022";

    static String FILE_NAME = "E:\\Longi Workspace\\myproject\\src\\main\\resources\\工作表3.xlsx";


    @Test
    public void getConnection() {
        try {
            Class.forName(DRIVER);
            Connection connection = DriverManager.getConnection(URL, USERNAME, PASSWORD);
            System.out.println("成功连接数据库");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("驱动不存在", e);
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @SneakyThrows
    @Test
    public void excelToData(){
        saveToDatabase(readFile());
    }

    @SneakyThrows
    public static List<SingleQuestion> readFile(){
        List<SingleQuestion> singleQuestions = new ArrayList<>();
        InputStream in = null;
        // 读取现有文件
        try (InputStream inputStream = new FileInputStream(FILE_NAME)) {
            in = DrmFileDecryptUtil.decryptFile(inputStream);
            Workbook workbook = WorkbookFactory.create(in);

            // 获取指定Sheet（不存在则创建）
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null) {
                // 从第2行开始读取（跳过标题行）
                for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                    Row row = sheet.getRow(r);
                    if (row == null) continue;

                    int y = 0;
                    // 解析每列数据
                    int id = (int) row.getCell(y).getNumericCellValue();
                    String question = row.getCell(++y).getStringCellValue();
                    String answer = row.getCell(++y).getStringCellValue();
                    String selectA = row.getCell(++y).getStringCellValue();
                    String selectB = row.getCell(++y).getStringCellValue();
                    String selectC = row.getCell(++y).getStringCellValue();
                    String selectD = row.getCell(++y).getStringCellValue();

//                    // 处理日期格式
//                    Date hireDate;
//                    Cell dateCell = row.getCell(4);
//                    if (dateCell.getCellType() == CellType.NUMERIC) {
//                        hireDate = new Date(dateCell.getDateCellValue().getTime());
//                    } else {
//                        hireDate = new Date(System.currentTimeMillis()); // 默认值
//                    }

                    singleQuestions.add(new SingleQuestion(id, question, answer, selectA, selectB,selectC,selectD));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            IOUtils.closeQuietly(in);
        }
        return singleQuestions;
    }


    @Data
    @AllArgsConstructor
    private static class SingleQuestion {
        private int id;
        private String question;
        private String answer;
        private String selectA;
        private String selectB;
        private String selectC;
        private String selectD;
    }

    // 存储到数据库
    @SneakyThrows
    private static void saveToDatabase(List<SingleQuestion> singleQuestions) throws SQLException {
        Class.forName(DRIVER);
        String sql = "INSERT INTO ias.question_single (id, question, answer, selectA, selectB,selectC,selectD) VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(URL, USERNAME, PASSWORD);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            // 设置自动提交为false，批量提交
            conn.setAutoCommit(false);

            for (SingleQuestion singleQuestion : singleQuestions) {
                pstmt.setInt(1, singleQuestion.getId());
                pstmt.setString(2, singleQuestion.getQuestion());
                pstmt.setString(3, singleQuestion.getAnswer());
                pstmt.setString(4, singleQuestion.getSelectA());
                pstmt.setString(5, singleQuestion.getSelectB());
                pstmt.setString(6, singleQuestion.getSelectC());
                pstmt.setString(7, singleQuestion.getSelectD());
                pstmt.addBatch(); // 添加到批处理
            }

            // 执行批处理
            int[] result = pstmt.executeBatch();
            conn.commit(); // 提交事务

            System.out.println("成功插入 " + result.length + " 条记录");
        }
    }


}
