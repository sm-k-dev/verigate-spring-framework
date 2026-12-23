package io.verigate.sentinel;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

/**
 * 서버가 시작되면 SentinelRule 목록을 detection_rule 테이블에 채워 둔다 (이미 있으면 건너뜀).
 */
@Component
public class SentinelRuleSeeder implements SmartInitializingSingleton {

    private final IncidentMapper incidentMapper;

    public SentinelRuleSeeder(IncidentMapper incidentMapper) {
        this.incidentMapper = incidentMapper;
    }

    @Override
    public void afterSingletonsInstantiated() {
        for (SentinelRule rule : SentinelRule.values()) {
            incidentMapper.insertRuleIfAbsent(rule.id(), rule.ruleName(), rule.description());
        }
    }
}
