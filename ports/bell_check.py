"""Check actual client and server pilot attachment on an isolated, remapped build."""
from pathlib import Path
import argparse
from client_check import probe,driver,play
from verify import inspect_run
from prepare import version
import json


def run():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("game")
    parser.add_argument("loader",choices=("fabric","forge"))
    parser.add_argument("--compile",action="store_true")
    args=parser.parse_args()
    game,loader=args.game,args.loader
    source=probe(game,loader)
    inc=(Path(__file__).parent/"checks"/"BellVisit.inc").read_text("utf8")
    if version(game)<(1,20,0):
        inc=inc.replace("player.getServerWorld()","player.getWorld()")
    if version(game)>=(1,21,2):
        inc=inc.replace(".getZ()+.5,0,89)",".getZ()+.5,java.util.Set.of(),0,89,true)")
    source=source[:source.index("            case 5 -> {")]+inc
    jar=driver(game,loader,"ClientProbe",source)
    if args.compile:
        print("Compiled",game,loader)
        return
    profile=play(game,loader,jar)
    summary=inspect_run(profile,"client",game,loader)
    (profile/"observations.json").write_text(json.dumps(summary,ensure_ascii=False,indent=2),"utf8")
    if summary["diagnostics"]:raise RuntimeError(summary["diagnostics"])
    for proof in ["Verified pilot offsets on both sides","Verified 176 steps and 44 depths"]:
        if not any(proof in line for line in summary["events"]):raise RuntimeError("Missing "+proof)
    if sum("Server verified lift at" in line for line in summary["events"])!=2:
        raise RuntimeError("Missing lift landing")


if __name__=="__main__":run()
