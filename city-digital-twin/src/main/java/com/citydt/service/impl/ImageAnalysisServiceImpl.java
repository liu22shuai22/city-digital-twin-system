package com.citydt.service.impl;

import com.citydt.model.dto.ImageAnalysisResultDto;
import com.citydt.service.ImageAnalysisService;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class ImageAnalysisServiceImpl implements ImageAnalysisService {

    private static final int MAX_WIDTH = 800;
    private static final int THRESHOLD = 30;

    @Override
    public ImageAnalysisResultDto analyzeImage(Path imagePath) {
        if (imagePath == null || !Files.isRegularFile(imagePath)) {
            return ImageAnalysisResultDto.failed("图片文件不存在");
        }

        BufferedImage originalImage;
        try {
            originalImage = ImageIO.read(imagePath.toFile());
        } catch (IOException e) {
            return ImageAnalysisResultDto.failed("图片读取失败，请重新拍摄");
        }

        if (originalImage == null) {
            return ImageAnalysisResultDto.failed("无法识别图片格式，请更换 JPG/PNG 后重试");
        }

        return analyzeBufferedImage(originalImage);
    }

    private ImageAnalysisResultDto analyzeBufferedImage(BufferedImage originalImage) {
        BufferedImage resizedImage = resizeImage(originalImage);

        int width = resizedImage.getWidth();
        int height = resizedImage.getHeight();
        int totalPixels = width * height;

        if (totalPixels <= 0) {
            return ImageAnalysisResultDto.failed("图片尺寸无效，请重新拍摄");
        }

        long greenPixels = 0;
        long bluePixels = 0;
        long grayPixels = 0;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = resizedImage.getRGB(x, y);
                Color color = new Color(rgb);
                int r = color.getRed();
                int g = color.getGreen();
                int b = color.getBlue();

                if (g > r + THRESHOLD && g > b + THRESHOLD) {
                    greenPixels++;
                }

                if (b > r + THRESHOLD && b > g + THRESHOLD) {
                    bluePixels++;
                }

                if (isGrayish(r, g, b)) {
                    grayPixels++;
                }
            }
        }

        float greenRatio = (float) greenPixels / totalPixels;
        float openness = (float) bluePixels / totalPixels;
        float enclosure = (float) grayPixels / totalPixels;

        int comfortScore = calculateComfortScore(greenRatio, openness, enclosure);
        String evaluation = generateEvaluation(comfortScore);

        ImageAnalysisResultDto result = new ImageAnalysisResultDto();
        result.setGreenRatio(Math.round(greenRatio * 10000) / 10000f);
        result.setOpenness(Math.round(openness * 10000) / 10000f);
        result.setEnclosure(Math.round(enclosure * 10000) / 10000f);
        result.setComfortScore(comfortScore);
        result.setEvaluation(evaluation);
        result.setSuccess(true);
        return result;
    }

    private BufferedImage resizeImage(BufferedImage originalImage) {
        int originalWidth = originalImage.getWidth();
        int originalHeight = originalImage.getHeight();

        if (originalWidth <= MAX_WIDTH) {
            return originalImage;
        }

        int newWidth = MAX_WIDTH;
        int newHeight = (int) ((double) originalHeight * MAX_WIDTH / originalWidth);

        BufferedImage resizedImage = new BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = resizedImage.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(originalImage, 0, 0, newWidth, newHeight, null);
        g.dispose();

        return resizedImage;
    }

    private boolean isGrayish(int r, int g, int b) {
        if (r >= 180 || g >= 180 || b >= 180) {
            return false;
        }
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        return (max - min) < 20;
    }

    private int calculateComfortScore(float greenRatio, float openness, float enclosure) {
        float greenScore = greenRatio * 100 * 0.5f;
        float opennessScore = openness * 100 * 0.3f;
        float enclosureScore = (1 - enclosure * 100) * 0.2f;

        if (enclosureScore < 0) {
            enclosureScore = 0;
        }

        float totalScore = greenScore + opennessScore + enclosureScore;
        return Math.min(100, Math.max(0, Math.round(totalScore)));
    }

    private String generateEvaluation(int score) {
        if (score >= 70) {
            return "绿树成荫，视野开阔，走着很舒服";
        } else if (score >= 50) {
            return "还行，有些绿化，但还有改善空间";
        } else if (score >= 30) {
            return "绿化较少，感觉有些压抑";
        } else {
            return "这里像水泥森林，急需增加绿化";
        }
    }
}
