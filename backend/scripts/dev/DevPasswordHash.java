import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

final class DevPasswordHash {
    private DevPasswordHash() {}

    public static void main(String[] args) {
        if (args.length == 3 && "--matches".equals(args[0])) {
            System.out.println(new BCryptPasswordEncoder(12).matches(args[1], args[2]));
            return;
        }
        if (args.length != 1) {
            throw new IllegalArgumentException("Provide exactly one development password");
        }
        System.out.println(new BCryptPasswordEncoder(12).encode(args[0]));
    }
}
