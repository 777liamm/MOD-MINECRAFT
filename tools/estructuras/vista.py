import sys, importlib
import kit
mod = importlib.import_module(sys.argv[1])
s = getattr(mod, sys.argv[2])()
out = sys.argv[3]
kit.render(s, int(sys.argv[4]) if len(sys.argv) > 4 else 9, int(sys.argv[5]) if len(sys.argv) > 5 else 0,
           int(sys.argv[6]) if len(sys.argv) > 6 else None).save(out)
print(len(s.blocks), s.bounds())
