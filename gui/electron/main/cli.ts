import { Option, program } from 'commander';

program
  .option('-p, --path <path>', 'set launch path')
  .option('-s, --steam', 'steam mode')
  .allowUnknownOption()
  // Allow passing arguments to Electron.
  .allowExcessArguments();

if (process.platform === 'linux') {
  const noUdevOption = new Option('--no-udev', 'disable udev warning');
  noUdevOption.negate = false;
  program.addOption(noUdevOption);
}

program.parse(process.argv);
export const options = program.opts();
