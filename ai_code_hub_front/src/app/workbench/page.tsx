import { requireSessionUser } from "@/lib/auth";
import WorkbenchHome from "./workbench-home";

export default async function WorkbenchPage() {
  await requireSessionUser();
  return <WorkbenchHome />;
}
