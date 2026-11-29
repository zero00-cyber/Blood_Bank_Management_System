package in.saksham.bloodbank.donor;

import java.util.List;

import in.saksham.bloodbank.domain.BloodGroup;
import in.saksham.bloodbank.donor.dto.AdminDonorResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/donors")
public class AdminDonorController {

    private final DonorService donorService;

    public AdminDonorController(DonorService donorService) {
        this.donorService = donorService;
    }

    @GetMapping
    public List<AdminDonorResponse> findDonors(@RequestParam BloodGroup bloodGroup) {
        return donorService.findDonorsForAdmin(bloodGroup);
    }
}
