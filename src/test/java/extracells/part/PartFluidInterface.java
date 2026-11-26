package extracells.part;

import net.minecraftforge.fluids.FluidTank;

public class PartFluidInterface extends PartECBase {
    private final FluidTank tank = new FluidTank(10000);
    private int fluidFilter = -1;

    public FluidTank getTank() { return tank; }
    public int getFluidFilter() { return fluidFilter; }
    public void setFluidFilter(int filter) { this.fluidFilter = filter; }
}
