package com.wk.project.drm;

import cn.net.drm.edi.client.DrmAgent;
import cn.net.drm.edi.exception.DrmException;
import cn.net.drm.io.IOUtils;
import org.junit.Test;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class StreamTest {

    private static final String EXCEL = ".xlsx";
    private static final String DOCX = ".docx";
    private static final String DOC = ".doc";
    private static final String PPTX = ".pptx";
    private static final String PDF = ".pdf";
    private static final String PNG = ".png";
    @Test
    public void testVerifyApiKey() throws DrmException {
        System.out.println(DrmAgent.getInstance().verifyApiKey("d26720bad600fffc2ee5794f6f01ae8d1"));
    }

    /**
     * 加密
     * @throws DrmException
     */
    @Test
    public void testEncryptBasicInputStream() throws DrmException {
        InputStream fis = null;
        OutputStream fos = null;
        try {
            long start = System.currentTimeMillis();
            fis = new FileInputStream(new File("D:\\加密测试文件\\追溯明细表导入模板.xlsx"));
            BufferedInputStream bis = new BufferedInputStream(fis);
            byte[] header = new byte[256];

            bis.mark(256);
            bis.read(header);
            bis.reset();

            boolean isEncryptFile = DrmAgent.getInstance().isEncrypted(header);

            if (!isEncryptFile) {
                fis = DrmAgent.getInstance().encryptBasicStream(bis, "test", 5);
            }
            fos = new FileOutputStream("D:\\加密测试文件\\追溯明细表导入模板-enc.xlsx");
            int len = 0;
            byte[] buffer = new byte[4096];
            while ((len = fis.read(buffer)) > 0) {
                fos.write(buffer, 0, len);
            }
            System.out.println("used:" + (System.currentTimeMillis() - start));
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            IOUtils.closeQuietly(fis);
            IOUtils.closeQuietly(fos);
        }
    }

    /**
     * 解密
     * @throws DrmException
     */
    @Test
    public void testDecryptInputStream() throws DrmException {
        InputStream fis = null;
        OutputStream fos = null;
        try {
            long start = System.currentTimeMillis();
//            String fileName = "资金计划数据导入模板V1.0";
            String fileName = "信用证台账模板-胡玥-20261123";
            String fileType = EXCEL;
            String pathName = "D:\\加密测试文件\\";
            String secondPathName= "test\\";
//            pathName = pathName+secondPathName;
            String dateStr = new SimpleDateFormat("yyyyMMdd").format(new Date());

            fis = new FileInputStream(new File(pathName +fileName +fileType));

            BufferedInputStream bis = new BufferedInputStream(fis);
            byte[] header = new byte[256];

            bis.mark(256);
            bis.read(header);
            bis.reset();

            boolean isEncryptFile = DrmAgent.getInstance().isEncrypted(header);

            if (isEncryptFile) {
                fis = DrmAgent.getInstance().decrypt(bis);
            }
//            fos = new FileOutputStream(pathName +fileName +"-decode"+fileType);
            fos = new FileOutputStream(pathName +fileName + "_" + dateStr + fileType);
            int len = 0;
            byte[] buffer = new byte[4096];
            while ((len = fis.read(buffer)) > 0) {
                fos.write(buffer, 0, len);
            }
            System.out.println("used:" + (System.currentTimeMillis() - start));
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            IOUtils.closeQuietly(fis);
            IOUtils.closeQuietly(fos);
        }
    }


    /**
     * 循环处理 test 目录下的所有文件:
     * 加密文件走 DrmAgent 解密, 未加密的直接复制, 结果输出到 decoded_yyyyMMdd 子目录。
     */
    @Test
    public void testBatchDecryptInputStream() throws DrmException {
        String pathName = "D:\\加密测试文件\\test\\";
        String dateStr = new SimpleDateFormat("yyyyMMdd").format(new Date());

        File dir = new File(pathName);
        File[] files = dir.listFiles();
        if (files == null) {
            System.out.println("目录不存在或不可读: " + dir.getAbsolutePath());
            return;
        }

        // 输出到独立子目录, 避免解密结果混在源目录里被下一轮重复处理
        File outDir = new File(dir, "decoded_" + dateStr);
        if (!outDir.exists() && !outDir.mkdirs()) {
            System.out.println("创建输出目录失败: " + outDir.getAbsolutePath());
            return;
        }

        int okCount = 0;
        int failCount = 0;

        for (File file : files) {
            // 只处理普通文件, 跳过子目录和 Excel 的 ~$ 临时文件
            if (!file.isFile() || file.getName().startsWith("~$")) {
                continue;
            }

            String fileName = file.getName();
            int dot = fileName.lastIndexOf('.');
            String name = dot > 0 ? fileName.substring(0, dot) : fileName;
            String ext  = dot > 0 ? fileName.substring(dot) : "";
            File outFile = new File(outDir, name + "_" + dateStr + ext);

            long start = System.currentTimeMillis();
            InputStream fis = null;
            OutputStream fos = null;
            BufferedInputStream bis = null;
            boolean isEncryptFile = false;
            try {
                bis = new BufferedInputStream(new FileInputStream(file));
                byte[] header = new byte[256];
                bis.mark(256);
                bis.read(header);
                bis.reset();

                isEncryptFile = DrmAgent.getInstance().isEncrypted(header);

                // 加密文件走解密流, 未加密直接用原流复制
                fis = isEncryptFile ? DrmAgent.getInstance().decrypt(bis) : bis;

                fos = new FileOutputStream(outFile);
                int len;
                byte[] buffer = new byte[4096];
                while ((len = fis.read(buffer)) != -1) {
                    fos.write(buffer, 0, len);
                }

                okCount++;
                System.out.println("[成功] " + fileName + " -> " + outFile.getName()
                        + " | 加密文件: " + isEncryptFile
                        + " | used:" + (System.currentTimeMillis() - start));
            } catch (Exception e) {
                failCount++;
                System.err.println("[失败] " + fileName + " : " + e.getMessage());
                e.printStackTrace();
            } finally {
                IOUtils.closeQuietly(fis);
                IOUtils.closeQuietly(fos);
                IOUtils.closeQuietly(bis);
            }
        }

        System.out.println("处理完成: 成功 " + okCount + " 个, 失败 " + failCount
                + " 个, 输出目录: " + outDir.getAbsolutePath());
    }
}
