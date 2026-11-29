import { AccountLayout } from "@/components/layout/account-layout";
import { LoginPage } from "@/features/auth/login-page";

export default function Page() {
  return <AccountLayout guestOnly><LoginPage /></AccountLayout>;
}
