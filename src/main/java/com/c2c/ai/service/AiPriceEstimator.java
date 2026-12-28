package com.c2c.ai.service;

import com.c2c.ai.mapper.ProductPriceMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 可解释的混合价格估算器。
 *
 * <p>融合：同品类历史成交均价 + 相似在售/已售商品价格（中位数）+ 成色修正 + 可见配件修正
 * + 模型建议价；输出 priceMin / priceMax / priceSuggest / confidence / priceBasis，
 * 并保证 priceMin ≤ priceSuggest ≤ priceMax。样本不足时扩大区间并标记 adviceOnly（仅供参考）。</p>
 *
 * <p>规则模式（模型不可用）仅用同品类历史成交均价给出参考区间。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiPriceEstimator {

    private final ProductPriceMapper productPriceMapper;

    /**
     * 估价入口。
     */
    public EstimateResult estimate(EstimateRequest req) {
        EstimateResult result = new EstimateResult();
        Long categoryId = req.getCategoryId();
        int condition = req.getCondition() == null || req.getCondition() < 1 || req.getCondition() > 4
                ? 2 : req.getCondition();

        // ① 市场数据
        BigDecimal soldAvg = null;
        long soldCnt = 0;
        Map<String, Object> soldStats = null;
        if (categoryId != null) {
            try {
                soldStats = productPriceMapper.avgPriceByCategory(categoryId);
            } catch (Exception e) {
                log.warn("历史成交均价查询失败: {}", e.getMessage());
            }
        }
        if (soldStats != null && soldStats.get("avgPrice") != null) {
            soldAvg = toDecimal(soldStats.get("avgPrice"));
            soldCnt = toLong(soldStats.get("cnt"));
            if (soldAvg != null && soldAvg.compareTo(BigDecimal.ZERO) <= 0) {
                soldAvg = null;
                soldCnt = 0;
            }
        }
        List<BigDecimal> similar = new ArrayList<>();
        if (categoryId != null) {
            try {
                List<BigDecimal> prices = productPriceMapper.similarPrices(categoryId, condition);
                if (prices != null) {
                    for (BigDecimal p : prices) {
                        if (p != null && p.compareTo(BigDecimal.ZERO) > 0) {
                            similar.add(p);
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("相似商品价格查询失败: {}", e.getMessage());
            }
        }
        BigDecimal similarMedian = median(similar);
        int similarCnt = similar.size();

        if (!req.isModelMode()) {
            return ruleEstimate(result, soldAvg, soldCnt, similarMedian, similarCnt);
        }
        return modelEstimate(req, result, soldAvg, soldCnt, similarMedian, similarCnt, condition);
    }

    /** 规则模式：同品类历史成交均价 ±20%（样本不足扩大为 ±30%），不使用条件/配件修正 */
    private EstimateResult ruleEstimate(EstimateResult r, BigDecimal soldAvg, long soldCnt,
                                        BigDecimal similarMedian, int similarCnt) {
        BigDecimal base;
        boolean usedSold = soldAvg != null;
        if (soldAvg != null) {
            base = soldAvg;
        } else if (similarMedian != null) {
            base = similarMedian;
        } else {
            r.setAdviceOnly(true);
            r.setUsedMarketStats(false);
            r.setConfidence(new BigDecimal("0.1000"));
            r.setPriceBasis("规则模式：暂无同分类历史成交数据，请手动定价");
            return r;
        }
        boolean enough = usedSold ? soldCnt >= 3 : similarCnt >= 3;
        BigDecimal spread = enough ? new BigDecimal("0.20") : new BigDecimal("0.30");
        BigDecimal suggest = money(base);
        BigDecimal min = money(suggest.multiply(BigDecimal.ONE.subtract(spread)));
        BigDecimal max = money(suggest.multiply(BigDecimal.ONE.add(spread)));
        applyRange(r, min, suggest, max);
        r.setUsedMarketStats(false);
        r.setAdviceOnly(!enough);
        r.setConfidence(enough ? new BigDecimal("0.3000") : new BigDecimal("0.2000"));
        String basis;
        if (usedSold) {
            basis = "规则模式：同品类历史成交均价 ¥" + money(soldAvg).toPlainString()
                    + "（已售 " + soldCnt + " 笔），按 ±" + percentText(spread) + " 给出参考区间";
        } else {
            basis = "规则模式：同分类在售/已售参考价中位数 ¥" + money(similarMedian).toPlainString()
                    + "（" + similarCnt + " 条），按 ±" + percentText(spread) + " 给出参考区间";
        }
        if (!enough) {
            basis += "；样本较少，区间已扩大，仅供参考";
        }
        r.setPriceBasis(truncate(basis, 500));
        return r;
    }

    /** 模型模式：市场基准 + 成色/配件修正 + 模型建议融合 */
    private EstimateResult modelEstimate(EstimateRequest req, EstimateResult r,
                                         BigDecimal soldAvg, long soldCnt,
                                         BigDecimal similarMedian, int similarCnt, int condition) {
        boolean usedMarket = false;
        BigDecimal marketBase = null;
        if (soldAvg != null && similarMedian != null) {
            marketBase = soldAvg.multiply(new BigDecimal("0.6"))
                    .add(similarMedian.multiply(new BigDecimal("0.4")));
        } else if (soldAvg != null) {
            marketBase = soldAvg;
        } else if (similarMedian != null) {
            marketBase = similarMedian;
        }

        BigDecimal conditionFactor = conditionFactor(condition);
        int accessoryCount = req.getAccessories() == null ? 0 : req.getAccessories().size();
        BigDecimal accessoryFactor = BigDecimal.ONE.add(
                new BigDecimal(Math.min(accessoryCount, 3)).multiply(new BigDecimal("0.03")));
        BigDecimal heuristic = null;
        if (marketBase != null) {
            heuristic = marketBase.multiply(conditionFactor).multiply(accessoryFactor);
            usedMarket = true;
        }

        BigDecimal modelSuggest = req.getModelSuggest();
        if (modelSuggest == null && req.getModelMin() != null && req.getModelMax() != null) {
            modelSuggest = req.getModelMin().add(req.getModelMax())
                    .divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP);
        }
        if (modelSuggest == null) {
            modelSuggest = req.getModelMin() != null ? req.getModelMin() : req.getModelMax();
        }

        List<String> basisParts = new ArrayList<>();
        if (soldAvg != null) {
            basisParts.add("同品类历史成交均价 ¥" + money(soldAvg).toPlainString() + "（已售 " + soldCnt + " 笔）");
        }
        if (similarMedian != null) {
            basisParts.add("相似商品参考价中位数 ¥" + money(similarMedian).toPlainString() + "（" + similarCnt + " 条）");
        }
        if (heuristic != null) {
            basisParts.add("成色修正 ×" + conditionFactor.stripTrailingZeros().toPlainString());
            if (accessoryCount > 0) {
                basisParts.add("可见配件修正 +" + Math.min(accessoryCount, 3) * 3 + "%");
            }
        }
        if (modelSuggest != null) {
            basisParts.add("模型建议 ¥" + money(modelSuggest).toPlainString());
        }
        if (req.getModelBasis() != null && !req.getModelBasis().isBlank()) {
            basisParts.add("模型依据：" + truncate(req.getModelBasis().trim(), 160));
        }

        // 完全没有可用价格信号
        BigDecimal suggest;
        BigDecimal spread;
        boolean adviceOnly = false;
        if (heuristic != null && modelSuggest != null) {
            suggest = heuristic.multiply(new BigDecimal("0.7")).add(modelSuggest.multiply(new BigDecimal("0.3")));
        } else if (heuristic != null) {
            suggest = heuristic;
        } else if (modelSuggest != null) {
            suggest = modelSuggest;
            adviceOnly = true;
        } else {
            r.setUsedMarketStats(false);
            r.setAdviceOnly(true);
            BigDecimal modelConf = req.getModelConfidence();
            r.setConfidence(modelConf != null ? modelConf : new BigDecimal("0.3000"));
            r.setPriceBasis(truncate("暂无足够价格参考："
                    + (basisParts.isEmpty() ? "请结合商品实际情况手动定价" : String.join("；", basisParts)), 500));
            return r;
        }

        // 区间宽度：样本越充分越窄
        if (usedMarket) {
            if (soldCnt >= 5 && similarCnt >= 3) {
                spread = new BigDecimal("0.12");
            } else if (soldCnt >= 3 || similarCnt >= 3) {
                spread = new BigDecimal("0.16");
            } else {
                spread = new BigDecimal("0.25");
                adviceOnly = true;
            }
        } else {
            spread = new BigDecimal("0.25");
        }
        suggest = money(suggest);
        BigDecimal low = suggest.multiply(BigDecimal.ONE.subtract(spread));
        BigDecimal high = suggest.multiply(BigDecimal.ONE.add(spread));

        // 模型也给出了区间时做边界融合（仅在有市场基准时；避免纯模型区间被扭曲）
        if (usedMarket && req.getModelMin() != null && req.getModelMax() != null
                && req.getModelMin().compareTo(BigDecimal.ZERO) > 0
                && req.getModelMax().compareTo(req.getModelMin()) >= 0) {
            BigDecimal blendedLow = low.multiply(new BigDecimal("0.6"))
                    .add(req.getModelMin().multiply(new BigDecimal("0.4")));
            BigDecimal blendedHigh = high.multiply(new BigDecimal("0.6"))
                    .add(req.getModelMax().multiply(new BigDecimal("0.4")));
            if (blendedHigh.compareTo(blendedLow) >= 0) {
                low = blendedLow;
                high = blendedHigh;
            }
        }
        BigDecimal min = money(low);
        BigDecimal max = money(high);
        if (suggest.compareTo(min) < 0) {
            suggest = min;
        } else if (suggest.compareTo(max) > 0) {
            suggest = max;
        }
        applyRange(r, min, suggest, max);
        r.setUsedMarketStats(usedMarket);
        r.setAdviceOnly(adviceOnly);

        // 置信度：数据充分度与模型自评融合
        BigDecimal dataConf;
        if (soldCnt >= 10) {
            dataConf = new BigDecimal("0.75");
        } else if (soldCnt >= 3) {
            dataConf = new BigDecimal("0.60");
        } else if (similarCnt >= 3) {
            dataConf = new BigDecimal("0.50");
        } else if (usedMarket) {
            dataConf = new BigDecimal("0.40");
        } else {
            dataConf = new BigDecimal("0.25");
        }
        BigDecimal modelConf = req.getModelConfidence();
        if (modelConf != null) {
            dataConf = dataConf.add(modelConf).divide(new BigDecimal("2"), 4, RoundingMode.HALF_UP);
        }
        if (adviceOnly && dataConf.compareTo(new BigDecimal("0.5500")) > 0) {
            dataConf = new BigDecimal("0.5500");
        }
        r.setConfidence(dataConf.setScale(4, RoundingMode.HALF_UP));

        if (adviceOnly) {
            basisParts.add("样本不足或参考有限，区间已扩大，仅供参考");
        }
        r.setPriceBasis(truncate(String.join("；", basisParts), 500));
        return r;
    }

    private void applyRange(EstimateResult r, BigDecimal min, BigDecimal suggest, BigDecimal max) {
        if (min.compareTo(new BigDecimal("0.01")) < 0) {
            min = new BigDecimal("0.01");
        }
        if (suggest.compareTo(min) < 0) {
            suggest = min;
        }
        if (max.compareTo(suggest) < 0) {
            max = suggest;
        }
        r.setPriceMin(min);
        r.setPriceSuggest(suggest);
        r.setPriceMax(max);
    }

    private BigDecimal conditionFactor(int condition) {
        return switch (condition) {
            case 1 -> new BigDecimal("1.15");
            case 2 -> new BigDecimal("1.05");
            case 4 -> new BigDecimal("0.85");
            default -> new BigDecimal("1.00");
        };
    }

    private BigDecimal median(List<BigDecimal> values) {
        if (values == null || values.isEmpty()) {
            return null;
        }
        List<BigDecimal> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        int n = sorted.size();
        if (n % 2 == 1) {
            return sorted.get(n / 2);
        }
        return sorted.get(n / 2 - 1).add(sorted.get(n / 2))
                .divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal money(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal toDecimal(Object raw) {
        try {
            return new BigDecimal(String.valueOf(raw));
        } catch (Exception e) {
            return null;
        }
    }

    private long toLong(Object raw) {
        if (raw == null) return 0;
        try {
            return new BigDecimal(String.valueOf(raw)).longValue();
        } catch (Exception e) {
            return 0;
        }
    }

    private String percentText(BigDecimal ratio) {
        return ratio.multiply(new BigDecimal("100")).setScale(0, RoundingMode.HALF_UP)
                .toPlainString() + "%";
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }

    /** 估价输入 */
    @Data
    public static class EstimateRequest {
        private Long categoryId;
        private Integer condition;
        private List<String> accessories;
        private boolean modelMode;
        private BigDecimal modelMin;
        private BigDecimal modelMax;
        private BigDecimal modelSuggest;
        private BigDecimal modelConfidence;
        private String modelBasis;
    }

    /** 估价结果 */
    @Data
    public static class EstimateResult {
        private BigDecimal priceMin;
        private BigDecimal priceMax;
        private BigDecimal priceSuggest;
        private BigDecimal confidence;
        private String priceBasis;
        private Boolean adviceOnly = false;
        private Boolean usedMarketStats = false;
    }
}
