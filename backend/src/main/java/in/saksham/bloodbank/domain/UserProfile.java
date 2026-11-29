package in.saksham.bloodbank.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

@Entity
@Table(name = "user_profiles")
public class UserProfile extends BaseEntity {

    @OneToOne(optional = false)
    @JoinColumn(name = "account_id", nullable = false, unique = true)
    private Account account;

    @NotBlank
    @Column(nullable = false, length = 120)
    private String fullName;

    @NotBlank
    @Pattern(regexp = "^[0-9+() .-]{7,20}$")
    @Column(nullable = false, length = 20)
    private String phone;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserType userType;

    @Enumerated(EnumType.STRING)
    @Column(length = 24)
    private Gender gender;

    protected UserProfile() {
    }

    public UserProfile(Account account, String fullName, String phone, UserType userType) {
        this(account, fullName, phone, userType, null);
    }

    public UserProfile(Account account, String fullName, String phone, UserType userType, Gender gender) {
        this.account = account;
        this.fullName = fullName;
        this.phone = phone;
        this.userType = userType;
        this.gender = gender;
    }

    public Account getAccount() { return account; }
    public String getFullName() { return fullName; }
    public String getPhone() { return phone; }
    public UserType getUserType() { return userType; }
    public Gender getGender() { return gender; }

    public void setFullName(String fullName) { this.fullName = fullName; }
    public void setPhone(String phone) { this.phone = phone; }
    public void setUserType(UserType userType) { this.userType = userType; }
    public void setGender(Gender gender) { this.gender = gender; }
}
