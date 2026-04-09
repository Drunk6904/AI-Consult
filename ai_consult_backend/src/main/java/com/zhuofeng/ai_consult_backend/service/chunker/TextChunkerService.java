package com.zhuofeng.ai_consult_backend.service.chunker;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class TextChunkerService {
    private static final Logger log = LoggerFactory.getLogger(TextChunkerService.class);

    private static final int DEFAULT_CHUNK_SIZE = 1000;
    private static final int DEFAULT_OVERLAP_SIZE = 100;

    public List<String> chunkText(String text) {
        return chunkText(text, DEFAULT_CHUNK_SIZE, DEFAULT_OVERLAP_SIZE);
    }

    public List<String> chunkText(String text, int chunkSize) {
        return chunkText(text, chunkSize, DEFAULT_OVERLAP_SIZE);
    }

    public List<String> chunkText(String text, int chunkSize, int overlapSize) {
        List<String> chunks = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return chunks;
        }

        if (chunkSize <= 0) {
            chunkSize = DEFAULT_CHUNK_SIZE;
        }
        if (overlapSize < 0) {
            overlapSize = 0;
        }
        if (overlapSize >= chunkSize) {
            overlapSize = chunkSize / 2;
        }

        String[] paragraphs = text.split("\\n");
        StringBuilder currentChunk = new StringBuilder();

        for (String paragraph : paragraphs) {
            if (paragraph.trim().isEmpty()) {
                continue;
            }

            if (currentChunk.length() + paragraph.length() + 1 <= chunkSize) {
                if (currentChunk.length() > 0) {
                    currentChunk.append("\n");
                }
                currentChunk.append(paragraph);
            } else {
                if (currentChunk.length() > 0) {
                    chunks.add(currentChunk.toString());
                    String overlapText = extractOverlapText(currentChunk.toString(), overlapSize);
                    currentChunk = new StringBuilder(overlapText);
                }

                if (paragraph.length() > chunkSize) {
                    chunks.addAll(splitLongParagraph(paragraph, chunkSize, overlapSize, currentChunk));
                    currentChunk = new StringBuilder();
                } else {
                    if (currentChunk.length() > 0) {
                        currentChunk.append("\n");
                    }
                    currentChunk.append(paragraph);
                }
            }
        }

        if (currentChunk.length() > 0) {
            chunks.add(currentChunk.toString());
        }

        return chunks;
    }

    private String extractOverlapText(String text, int overlapSize) {
        if (text.length() <= overlapSize) {
            return text;
        }

        int startIndex = text.length() - overlapSize;
        String overlap = text.substring(startIndex);

        int newlineIndex = overlap.indexOf("\n");
        if (newlineIndex != -1 && newlineIndex < overlap.length() / 2) {
            overlap = overlap.substring(newlineIndex + 1);
        }

        return overlap;
    }

    private List<String> splitLongParagraph(String paragraph, int chunkSize, int overlapSize, StringBuilder initialChunk) {
        List<String> chunks = new ArrayList<>();
        String[] sentences = paragraph.split("(?<=[。！？.!?])");
        StringBuilder currentChunk = new StringBuilder(initialChunk);

        for (String sentence : sentences) {
            if (sentence.trim().isEmpty()) {
                continue;
            }

            if (currentChunk.length() + sentence.length() <= chunkSize) {
                currentChunk.append(sentence);
            } else {
                if (currentChunk.length() > 0) {
                    chunks.add(currentChunk.toString());
                    String overlapText = extractOverlapText(currentChunk.toString(), overlapSize);
                    currentChunk = new StringBuilder(overlapText);
                }

                if (sentence.length() > chunkSize) {
                    chunks.addAll(splitLongSentence(sentence, chunkSize, overlapSize, currentChunk));
                    currentChunk = new StringBuilder();
                } else {
                    currentChunk.append(sentence);
                }
            }
        }

        if (currentChunk.length() > 0) {
            chunks.add(currentChunk.toString());
        }

        return chunks;
    }

    private List<String> splitLongSentence(String sentence, int chunkSize, int overlapSize, StringBuilder initialChunk) {
        List<String> chunks = new ArrayList<>();
        int index = 0;
        int length = sentence.length();
        StringBuilder currentChunk = new StringBuilder(initialChunk);

        while (index < length) {
            int remaining = length - index;
            int availableSpace = chunkSize - currentChunk.length();

            if (remaining <= availableSpace) {
                currentChunk.append(sentence.substring(index));
                index = length;
            } else {
                int take = availableSpace;
                currentChunk.append(sentence.substring(index, index + take));
                index += take;

                chunks.add(currentChunk.toString());
                String overlapText = extractOverlapText(currentChunk.toString(), overlapSize);
                currentChunk = new StringBuilder(overlapText);
            }
        }

        if (currentChunk.length() > 0 && !chunks.contains(currentChunk.toString())) {
            chunks.add(currentChunk.toString());
        }

        return chunks;
    }
}
