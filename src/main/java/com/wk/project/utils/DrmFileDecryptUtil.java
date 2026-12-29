package com.wk.project.utils;

import cn.hutool.core.io.FileUtil;
import cn.net.drm.edi.client.DrmAgent;
import cn.net.drm.edi.client.DrmAgentInf;
import cn.net.drm.edi.exception.DrmException;
import cn.net.drm.edi.header.reader.DrmFileInfo;
import com.longi.msp.common.utils.ApplicationHomeUtil;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.RandomStringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Drm解密帮助类
 *
 * @author jiaoxiaoyong
 * @date 2022/07/20 14:08
 **/
public class DrmFileDecryptUtil {
    private static Logger log = LoggerFactory.getLogger(DrmFileDecryptUtil.class);
    private static final String FILE_PATH =
            ApplicationHomeUtil.getCurrentPath(DrmFileDecryptUtil.class) + "drm-config" + File.separator;
    private static final String DRM_CONFIG_FILE_NAME = "drm-config.properties";
//    private static final String DRM_CONFIG_FILE = FILE_PATH + DRM_CONFIG_FILE_NAME;
    private static final String DRM_CONFIG_FILE =  DRM_CONFIG_FILE_NAME;


    /**
     * drm解密输入流，并返回解密输出流
     *
     * @param is 输入流
     * @return 输出流
     * @throws DrmException 异常
     * @throws IOException  异常
     */
    public static InputStream decryptFile(InputStream is) throws DrmException {
        InputStream fis = is;
        OutputStream fos = null;
        try {
            long start = System.currentTimeMillis();
            BufferedInputStream bis = new BufferedInputStream(fis);
            byte[] header = new byte[256];
            bis.mark(256);
            bis.read(header);// NOSONAR
            bis.reset();

            boolean isEncryptFile = DrmAgent.getInstance().isEncrypted(header);
            if (isEncryptFile) {
                fis = DrmAgent.getInstance().decrypt(bis);
            } else {
                // 注意：不能返回入参is,因为在前面的过程中已经修改了is，需要返回bis
                fis = bis;
            }
            System.out.println("used:" + (System.currentTimeMillis() - start));
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            cn.net.drm.io.IOUtils.closeQuietly(fis);
            cn.net.drm.io.IOUtils.closeQuietly(fos);
        }
        return is;
    }

    /**
     * drm解密输入流，并返回加密输出流
     *
     * @param is 输入流
     * @return 输出流
     * @throws DrmException 异常
     * @throws IOException  异常
     */
    public static InputStream encryptFile(InputStream is) throws DrmException {
        return encryptFile(is, "test", 5);
    }

    /**
     * drm解密输入流，并返回加密输出流
     *
     * @param is 输入流
     * @return 输出流
     * @throws DrmException 异常
     * @throws IOException  异常
     * @Param auther 加密人
     */
    public InputStream encryptFile(InputStream is, String auther) throws DrmException {
        return encryptFile(is, auther, 5);
    }

    /**
     * drm解密输入流，并返回加密输出流
     *
     * @param is 输入流
     * @return 输出流
     * @throws DrmException 异常
     * @throws IOException  异常
     * @Param auther 加密人
     * @Param permLevel 密级
     */
    public static InputStream encryptFile(InputStream is, String auther, int permLevel) throws DrmException {
        InputStream fis = null;
        OutputStream fos = null;
        try {
            long start = System.currentTimeMillis();
            // 加解密处理
            BufferedInputStream bis = new BufferedInputStream(is);
            byte[] header = new byte[256];
            bis.mark(256);
            bis.read(header);// NOSONAR
            bis.reset();

            boolean isEncryptFile = DrmAgent.getInstance().isEncrypted(header);
            if (!isEncryptFile) {
                log.info("文件未加密,开始进行加密操作...");
                is = DrmAgent.getInstance().encryptBasicStream(bis, auther, permLevel);
                log.info("文件DRM加密完成...");
            } else {
                log.info("文件已加密，不需要进行加密操作...");
                // 注意：不能返回入参is,因为在前面的过程中已经修改了is，需要返回bis
                is = bis;
            }
            System.out.println("used:" + (System.currentTimeMillis() - start));
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            cn.net.drm.io.IOUtils.closeQuietly(fis);
            cn.net.drm.io.IOUtils.closeQuietly(fos);
        }
        return is;
    }

    /**
     * Encrypts a file and saves it to the destination directory.
     *
     * @param originalFileFullPath The full path of the file to be encrypted.
     * @param destDir              The directory where the encrypted file will be saved.
     * @return Returns the full path of the encrypted file, or null if the operation fails.
     */
    public String encryptFile(String originalFileFullPath, String destDir) {
        FileInputStream fis = null;
        InputStream encryptFis = null;
        FileOutputStream fos = null;
        try {
            String fileName = FileUtil.getName(originalFileFullPath);
            FileUtils.forceMkdir(new File(destDir));
            String encryptFileFullPath = destDir + fileName;
            log.info("文件导出生成的原始文件全路径:{},加密后的文件全路径:{}", originalFileFullPath, encryptFileFullPath);
            // 加密生成新文件
            fis = new FileInputStream(originalFileFullPath);
            encryptFis = encryptFile(fis);
            fos = new FileOutputStream(encryptFileFullPath);
            IOUtils.copy(encryptFis, fos);
            log.info("文件导出原始文件加密成功 !");
            return encryptFileFullPath;
        } catch (Exception ex) {
            log.error("文件加密异常 !" + ex.getMessage(), ex);
            return null;
        } finally {
            IOUtils.closeQuietly(fos, encryptFis, fis);
        }
    }

    /**
     * 根据导入/上传的文件片段生产临时文件
     *
     * @param multipartFile MultipartFile
     * @return 返回临时文件绝对路径
     */
    public String createTempFileFromForm(MultipartFile multipartFile) {
        // 1. 先生成临时加密文件
        InputStream is = null;
        OutputStream os = null;

        String fileName = multipartFile.getOriginalFilename();
        String tempFileName = getRandomFileNamePrefix() + fileName;
        String tempFilePath = FILE_PATH + tempFileName;
        try {
            FileUtils.forceMkdir(new File(FILE_PATH));
            is = new BufferedInputStream(multipartFile.getInputStream());
            os = new BufferedOutputStream(Files.newOutputStream(Paths.get(tempFilePath)));
            IOUtils.copyLarge(is, os);
            log.info("根据上传文件[{}]生成临时文件[{}]成功.", fileName, tempFileName);
            return tempFilePath;
        } catch (Exception e) {
            log.error("临时文件" + tempFilePath + "生成失败 !" + e.getMessage(), e);
        } finally {
            IOUtils.closeQuietly(is);
            IOUtils.closeQuietly(os);
        }
        return null;
    }

    /**
     * 解密文件,生成解密文件并删除原加密文件
     *
     * @param encryptFile    加密文件
     * @param deleteOriginal 可选参数，解密成功后是否删除原文件，默认不删除; 如果解密失败无论是否为true都不删除
     * @return 生成的解密文件全路径
     * @throws Exception 异常
     */
    public String doDecryptFile(File encryptFile, Boolean... deleteOriginal) throws Exception {
        log.info("begin decrypt file [{}] ", encryptFile.getName());
        // 构建临时解密文件生成路径
        String fileDir =
                null != encryptFile.getParentFile() ? encryptFile.getParentFile().getCanonicalPath() : FILE_PATH;
        if (!fileDir.endsWith(File.separator)) {
            fileDir += File.separator;
        }

        String decryptFilePath = fileDir + "decrypt_" + getRandomFileNamePrefix() + encryptFile.getName();
        OutputStream fos = null;
        BufferedInputStream bis = null;
        InputStream fis = null;
        // 是否解密成功
        boolean flag = false;
        try {
            long start = System.currentTimeMillis();
            bis = new BufferedInputStream(Files.newInputStream(Paths.get(encryptFile.getAbsolutePath())));
            byte[] header = new byte[256];

            bis.mark(256);
            bis.read(header);// NOSONAR
            bis.reset();

            // 判断是否为加密文件
            boolean isEncryptFile = DrmAgent.getInstance(DRM_CONFIG_FILE).isEncrypted(header);
            if (isEncryptFile) {
                fis = DrmAgent.getInstance(DRM_CONFIG_FILE).decrypt(bis);
            } else {
                // 注意：在前面的过程中已经修改了is，需要返回bis
                fis = bis;
            }

            fos = Files.newOutputStream(Paths.get(decryptFilePath));
            IOUtils.copyLarge(fis, fos);
            log.info("decrypt file [{}] success, cost time : {} ms", encryptFile.getName(),
                    (System.currentTimeMillis() - start));
            flag = true;
        } catch (Exception e) {
            log.error("文件解密失败 !" + e.getMessage(), e);
            throw e;
        } finally {
            IOUtils.closeQuietly(bis);
            IOUtils.closeQuietly(fis);
            IOUtils.closeQuietly(fos);
            if (flag && null != deleteOriginal && deleteOriginal.length != 0 && deleteOriginal[0]) {
                System.gc();
                boolean deleteOk = FileUtils.deleteQuietly(encryptFile);
                log.info("删除原文件:{} ,成功:{}", encryptFile.getName(), deleteOk);
            }
        }
        return decryptFilePath;
    }

    /**
     * 获取文件的锁级别
     *
     * @param f 要评估安全级别的文件对象
     * @return 文件的安全级别，以整数表示(5表示绿锁,-1表示未加锁)
     * @throws Exception 如果在评估安全级别过程中遇到任何错误，如文件无法访问或读取，将抛出此异常
     */
    public static int getSecretLevel(File f) throws Exception {
        try {
            DrmAgentInf drmAgentInf = DrmAgent.getInstance(DRM_CONFIG_FILE);
            boolean encrypted = drmAgentInf.isEncrypted(f);
            if (encrypted) {
                DrmFileInfo drmFileInfo = drmAgentInf.getDrmFileInfo(f);
                return drmFileInfo.getSecretLevelId();
            }
        } catch (Exception ex) {
            log.error("获取文件密级异常 ! " + ex.getMessage(), ex);
            throw ex;
        }
        return -1;
    }

    private static String getRandomFileNamePrefix() {
        return RandomStringUtils.random(6, true, true) + "_";
    }

    // @Autowired
    // private DistributedLock distributedLock;



    public static void main(String[] args) throws Exception {
        String[] t = {"E:\\study\\linux\\Linux高性能服务器编程.pdf"};
        for (String s : t) {
            new DrmFileDecryptUtil().doDecryptFile(new File(s), false);
        }
    }
}
