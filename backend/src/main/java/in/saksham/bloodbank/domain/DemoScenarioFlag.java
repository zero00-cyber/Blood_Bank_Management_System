package in.saksham.bloodbank.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "demo_scenario_flags")
public class DemoScenarioFlag {
    @Id
    private String id;

    protected DemoScenarioFlag() { }
    public DemoScenarioFlag(String id) { this.id = id; }
    public String getId() { return id; }
}
